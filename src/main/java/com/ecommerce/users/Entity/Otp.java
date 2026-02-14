package com.ecommerce.users.Entity;

import jakarta.persistence.*;
import lombok.Data;

import java.util.Date;

@Data
@Entity
@Table(name = "e_otp",schema="commerce_authentication")
public class Otp {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Basic(optional = false)
    @Column(name = "id")
    private Long id;

    @Column(name = "email", nullable = false)
    private String email;

    @Column(name = "otp", nullable = false)
    private String otp;

    @Column(name = "created_date")
    private Date createdDate;

    @Column(name = "expires_at")
    private Date expiresAt;

    @Column(name = "is_consumed")
    private Boolean isConsumed;

    @Column(name = "attempts")
    private Integer attempts;
}
