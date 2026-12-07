package com.enesincekara.kontenjan.atolye;

import org.springframework.data.annotation.Id;
import org.springframework.data.relational.core.mapping.Table;

@Table("atolye")
public record Atolye(@Id Long id, String baslik, int kapasite, int kalanKoltuk) {}
