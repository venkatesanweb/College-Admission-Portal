package com.college.admission.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import lombok.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "colleges")
@Getter
@Setter
@NoArgsConstructor
@AllArgsConstructor
@Builder
public class College {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String name;

    @Column(name = "unique_slug", unique = true)
    private String uniqueSlug;

    @Column(length = 1000)
    private String description;

    private String address;

    private String contactEmail;

    private String contactPhone;

    @Lob
    @Column(name = "prospectus_text", columnDefinition = "LONGTEXT")
    private String prospectusText;

    @Lob
    @Column(name = "prospectus_pdf_base64", columnDefinition = "LONGTEXT")
    private String prospectusPdfBase64;

    @Column(name = "prospectus_file_name")
    private String prospectusFileName;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    @Column(name = "updated_at")
    private LocalDateTime updatedAt;

    @JsonIgnore
    @OneToMany(mappedBy = "college")
    private List<User> users = new ArrayList<>();

    @JsonIgnore
    @OneToMany(mappedBy = "college")
    private List<Course> courses = new ArrayList<>();

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }
}
