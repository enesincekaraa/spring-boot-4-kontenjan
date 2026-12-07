package com.enesincekara.kontenjan.kayit;

import java.util.UUID;
import com.enesincekara.kontenjan.atolye.AtolyeRepository;
import org.springframework.dao.DuplicateKeyException;
import org.springframework.jdbc.core.simple.JdbcClient;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class KayitServisi {
    private final JdbcClient jdbc;
    private final AtolyeRepository atolyeler;

    public KayitServisi(JdbcClient jdbc, AtolyeRepository atolyeler) {
        this.jdbc = jdbc;
        this.atolyeler = atolyeler;
    }

    @Transactional
    public Kayit kaydet(long atolyeId, String katilimci, int adet) {
        if (adet < 1 || adet > 4) {
            throw new GecersizAdet();
        }
        int etkilenen = jdbc.sql("""
                UPDATE atolye SET kalan_koltuk = kalan_koltuk - :adet
                WHERE id = :id AND kalan_koltuk >= :adet
                """).param("adet", adet).param("id", atolyeId).update();
        if (etkilenen == 0) {
            if (!atolyeler.existsById(atolyeId)) {
                throw new Bulunamadi("Atölye bulunamadı.");
            }
            throw new KayitCakismasi("İstenen sayıda koltuk kalmadı.");
        }

        Kayit kayit = new Kayit(UUID.randomUUID(), atolyeId, adet);
        try {
            jdbc.sql("""
                    INSERT INTO kayit (id, atolye_id, katilimci, adet)
                    VALUES (:id, :atolye, :katilimci, :adet)
                    """).param("id", kayit.id()).param("atolye", atolyeId)
                    .param("katilimci", katilimci).param("adet", adet).update();
        } catch (DuplicateKeyException ex) {
            throw new KayitCakismasi("Bu atölyeye zaten kayıtlısınız.", ex);
        }
        return kayit;
    }

    public Kayit kaydiBul(UUID id, String katilimci) {
        return jdbc.sql("""
                SELECT id, atolye_id, adet FROM kayit
                WHERE id = :id AND katilimci = :katilimci
                """).param("id", id).param("katilimci", katilimci)
                .query(Kayit.class).optional()
                .orElseThrow(() -> new Bulunamadi("Kayıt bulunamadı."));
    }

    static class Bulunamadi extends RuntimeException {
        Bulunamadi(String message) { super(message); }
    }
    static class KayitCakismasi extends RuntimeException {
        KayitCakismasi(String message) { super(message); }
        KayitCakismasi(String message, Throwable cause) { super(message, cause); }
    }
    static class GecersizAdet extends RuntimeException {
        GecersizAdet() { super("Bir başvuruda 1 ile 4 arasında koltuk seçebilirsiniz."); }
    }
}
