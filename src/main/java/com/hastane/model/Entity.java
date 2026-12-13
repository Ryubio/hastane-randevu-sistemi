package com.hastane.model;

/** Veritabanında birincil anahtarı olan tüm varlıkların ortak sözleşmesi. */
public interface Entity {
    Integer getId();

    void setId(Integer id);
}
