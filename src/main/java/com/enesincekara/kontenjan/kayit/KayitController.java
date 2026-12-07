package com.enesincekara.kontenjan.kayit;

import java.net.URI;
import java.security.Principal;
import java.util.UUID;
import jakarta.validation.Valid;
import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import org.springframework.http.ResponseEntity;
import org.springframework.security.web.csrf.CsrfToken;
import org.springframework.web.bind.annotation.*;

@RestController
@RequestMapping("/api")
public class KayitController {
    private final KayitServisi servis;

    public KayitController(KayitServisi servis) {
        this.servis = servis;
    }

    public record KayitIstegi(@Min(1) @Max(4) int adet) {}
    public record OturumBelirteci(String token) {}

    @GetMapping("/oturum/csrf")
    public OturumBelirteci csrf(CsrfToken csrfToken) {
        return new OturumBelirteci(csrfToken.getToken());
    }

    @PostMapping("/atolyeler/{id}/kayitlar")
    public ResponseEntity<Kayit> kaydet(@PathVariable long id,
                                        @Valid @RequestBody KayitIstegi istek,
                                        Principal kullanici) {
        Kayit kayit = servis.kaydet(id, kullanici.getName(), istek.adet());
        return ResponseEntity.created(URI.create("/api/kayitlar/" + kayit.id())).body(kayit);
    }

    @GetMapping("/kayitlar/{id}")
    public Kayit getir(@PathVariable UUID id, Principal kullanici) {
        return servis.kaydiBul(id, kullanici.getName());
    }
}
