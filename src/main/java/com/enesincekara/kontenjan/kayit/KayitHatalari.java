package com.enesincekara.kontenjan.kayit;

import org.springframework.http.HttpStatus;
import org.springframework.http.ProblemDetail;
import org.springframework.web.bind.annotation.ExceptionHandler;
import org.springframework.web.bind.annotation.RestControllerAdvice;

@RestControllerAdvice
public class KayitHatalari {
    @ExceptionHandler(KayitServisi.Bulunamadi.class)
    ProblemDetail bulunamadi(KayitServisi.Bulunamadi hata) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.NOT_FOUND, hata.getMessage());
    }

    @ExceptionHandler(KayitServisi.KayitCakismasi.class)
    ProblemDetail cakisma(KayitServisi.KayitCakismasi hata) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.CONFLICT, hata.getMessage());
    }

    @ExceptionHandler(KayitServisi.GecersizAdet.class)
    ProblemDetail gecersiz(KayitServisi.GecersizAdet hata) {
        return ProblemDetail.forStatusAndDetail(HttpStatus.BAD_REQUEST, hata.getMessage());
    }
}
