package com.enesincekara.kontenjan;

import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.boot.webmvc.test.autoconfigure.AutoConfigureMockMvc;
import org.springframework.http.MediaType;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.test.web.servlet.MockMvc;
import org.springframework.test.web.servlet.request.MockHttpServletRequestBuilder;

import static org.assertj.core.api.Assertions.assertThat;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.csrf;
import static org.springframework.security.test.web.servlet.request.SecurityMockMvcRequestPostProcessors.user;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.get;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

@SpringBootTest(properties = {
        "spring.datasource.url=${KONTENJAN_TEST_DB_URL:jdbc:tc:postgresql:17-alpine:///kontenjan_test}",
        "spring.datasource.username=${KONTENJAN_TEST_DB_USER:test}",
        "spring.datasource.password=${KONTENJAN_TEST_DB_PASSWORD:test}",
        "spring.security.user.password=test-ortami"
})
@AutoConfigureMockMvc
class KontenjanTest {
    @Autowired MockMvc mvc;
    @Autowired JdbcClient jdbc;

    @Test
    void varsayilanSurumBasligiGosterir() throws Exception {
        long id = atolyeAc(2);
        mvc.perform(get("/api/atolyeler/{id}", id))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.baslik").value("Deneme atölyesi"))
                .andExpect(jsonPath("$.kalanKoltuk").doesNotExist());
    }

    @Test
    void ikinciSurumKalanKoltuguGosterir() throws Exception {
        long id = atolyeAc(3);
        mvc.perform(get("/api/atolyeler/{id}", id).header("API-Version", "2"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.kalanKoltuk").value(3));
    }

    @Test
    void desteklenmeyenSurumReddedilir() throws Exception {
        mvc.perform(get("/api/atolyeler/1").header("API-Version", "9"))
                .andExpect(status().isBadRequest());
    }

    @Test
    void kaydiSahibiLocationUzerindenOkur() throws Exception {
        long id = atolyeAc(4);
        String konum = mvc.perform(basvuru(id, "deniz", 2))
                .andExpect(status().isCreated())
                .andExpect(header().exists("Location"))
                .andReturn().getResponse().getHeader("Location");
        mvc.perform(get(konum).with(user("deniz").roles("KATILIMCI")))
                .andExpect(status().isOk()).andExpect(jsonPath("$.adet").value(2));
        mvc.perform(get(konum).with(user("irmak").roles("KATILIMCI")))
                .andExpect(status().isNotFound());
        assertThat(kalan(id)).isEqualTo(2);
    }

    @Test
    void gecersizAdetKapasiteyiDegistirmez() throws Exception {
        long id = atolyeAc(4);
        for (int adet : List.of(0, 5)) {
            mvc.perform(basvuru(id, "deniz", adet)).andExpect(status().isBadRequest());
        }
        assertThat(kalan(id)).isEqualTo(4);
    }

    @Test
    void olmayanAtolyeBulunamadiDoner() throws Exception {
        mvc.perform(basvuru(-1, "deniz", 1)).andExpect(status().isNotFound());
    }

    @Test
    void yinelenenKayitKoltukDusumunuGeriAlir() throws Exception {
        long id = atolyeAc(3);
        mvc.perform(basvuru(id, "deniz", 1)).andExpect(status().isCreated());
        mvc.perform(basvuru(id, "deniz", 1)).andExpect(status().isConflict())
                .andExpect(content().contentTypeCompatibleWith(MediaType.APPLICATION_PROBLEM_JSON));
        assertThat(kalan(id)).isEqualTo(2);
        assertThat(kayitSayisi(id)).isOne();
    }

    @Test
    void kimlikRolVeCsrfAyriAyriDogrulanir() throws Exception {
        long id = atolyeAc(1);
        mvc.perform(get("/api/oturum/csrf")).andExpect(status().isUnauthorized());
        mvc.perform(istek(id, 1).with(user("deniz").roles("KATILIMCI")))
                .andExpect(status().isForbidden());
        mvc.perform(istek(id, 1).with(user("deniz").roles("IZLEYICI")).with(csrf()))
                .andExpect(status().isForbidden());
        assertThat(kalan(id)).isOne();
    }

    @Test
    void sonKoltugaEszamanliIkiKisiBasvurur() throws Exception {
        long id = atolyeAc(1);
        var hazir = new CountDownLatch(2);
        var baslat = new CountDownLatch(1);
        try (var isler = Executors.newVirtualThreadPerTaskExecutor()) {
            var sonuclar = List.of("deniz", "irmak").stream()
                    .map(isim -> isler.submit(() -> {
                        hazir.countDown();
                        if (!baslat.await(5, TimeUnit.SECONDS)) {
                            throw new IllegalStateException("Başlangıç sinyali gelmedi.");
                        }
                        return mvc.perform(basvuru(id, isim, 1)).andReturn().getResponse().getStatus();
                    })).toList();
            assertThat(hazir.await(5, TimeUnit.SECONDS)).isTrue();
            baslat.countDown();
            assertThat(List.of(sonuclar.get(0).get(10, TimeUnit.SECONDS),
                            sonuclar.get(1).get(10, TimeUnit.SECONDS)))
                    .containsExactlyInAnyOrder(201, 409);
        }
        assertThat(kalan(id)).isZero();
        assertThat(kayitSayisi(id)).isOne();
    }

    private long atolyeAc(int kapasite) {
        return jdbc.sql("""
                INSERT INTO atolye (baslik, kapasite, kalan_koltuk)
                VALUES ('Deneme atölyesi', :kapasite, :kapasite) RETURNING id
                """).param("kapasite", kapasite).query(Long.class).single();
    }

    private int kalan(long id) {
        return jdbc.sql("SELECT kalan_koltuk FROM atolye WHERE id = :id")
                .param("id", id).query(Integer.class).single();
    }

    private long kayitSayisi(long id) {
        return jdbc.sql("SELECT COUNT(*) FROM kayit WHERE atolye_id = :id")
                .param("id", id).query(Long.class).single();
    }

    private MockHttpServletRequestBuilder istek(long id, int adet) {
        return post("/api/atolyeler/{id}/kayitlar", id)
                .contentType(MediaType.APPLICATION_JSON)
                .content("{\"adet\":" + adet + "}");
    }

    private MockHttpServletRequestBuilder basvuru(long id, String isim, int adet) {
        return istek(id, adet).with(user(isim).roles("KATILIMCI")).with(csrf());
    }
}
