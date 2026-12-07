package com.enesincekara.kontenjan.atolye;

import org.springframework.http.HttpStatus;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;
import org.springframework.web.server.ResponseStatusException;

@RestController
@RequestMapping("/api/atolyeler/{id}")
public class AtolyeController {
    private final AtolyeRepository atolyeler;

    public AtolyeController(AtolyeRepository atolyeler) {
        this.atolyeler = atolyeler;
    }

    public record Ozet(long id, String baslik) {}
    public record Durum(long id, String baslik, int kalanKoltuk) {}

    @GetMapping(version = "1")
    public ResponseEntity<Ozet> ozet(@PathVariable long id) {
        Atolye atolye = bul(id);
        return ResponseEntity.ok().varyBy("API-Version")
                .body(new Ozet(atolye.id(), atolye.baslik()));
    }

    @GetMapping(version = "2")
    public ResponseEntity<Durum> durum(@PathVariable long id) {
        Atolye atolye = bul(id);
        return ResponseEntity.ok().varyBy("API-Version")
                .body(new Durum(atolye.id(), atolye.baslik(), atolye.kalanKoltuk()));
    }

    private Atolye bul(long id) {
        return atolyeler.findById(id).orElseThrow(() ->
                new ResponseStatusException(HttpStatus.NOT_FOUND, "Atölye bulunamadı."));
    }
}
