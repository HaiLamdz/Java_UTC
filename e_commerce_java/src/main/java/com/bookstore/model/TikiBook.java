package com.bookstore.model;

import jakarta.persistence.Column;
import jakarta.persistence.Entity;
import jakarta.persistence.GeneratedValue;
import jakarta.persistence.GenerationType;
import jakarta.persistence.Id;
import jakarta.persistence.Table;

@Entity
@Table(name = "tiki_books")
public class TikiBook {
    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;
    @Column(name = "tiki_product_id", nullable = false, unique = true, length = 40)
    private String tikiProductId;
    public Long getId() { return id; }
    public String getTikiProductId() { return tikiProductId; }
    public void setTikiProductId(String tikiProductId) { this.tikiProductId = tikiProductId; }
}
