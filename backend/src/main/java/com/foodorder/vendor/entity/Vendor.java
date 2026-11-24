package com.foodorder.vendor.entity;

import com.foodorder.user.entity.User;
import jakarta.persistence.*;
import lombok.*;

@Entity
@Table(name = "vendors")
@Data
@Builder
@NoArgsConstructor
@AllArgsConstructor
public class Vendor {

    @Id
    private String id;

    @OneToOne
    @MapsId
    @JoinColumn(name = "id")
    private User user;

    @Column(nullable = false)
    private String businessName;

    private String phone;
    private String address;
}
