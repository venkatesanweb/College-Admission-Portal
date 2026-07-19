package com.college.admission.entity;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "colleges")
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

    public College() {}

    public College(Long id, String name, String uniqueSlug, String description, String address, String contactEmail, String contactPhone, String prospectusText, String prospectusPdfBase64, String prospectusFileName, LocalDateTime createdAt, LocalDateTime updatedAt, List<User> users, List<Course> courses) {
        this.id = id;
        this.name = name;
        this.uniqueSlug = uniqueSlug;
        this.description = description;
        this.address = address;
        this.contactEmail = contactEmail;
        this.contactPhone = contactPhone;
        this.prospectusText = prospectusText;
        this.prospectusPdfBase64 = prospectusPdfBase64;
        this.prospectusFileName = prospectusFileName;
        this.createdAt = createdAt;
        this.updatedAt = updatedAt;
        this.users = users != null ? users : new ArrayList<>();
        this.courses = courses != null ? courses : new ArrayList<>();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public String getUniqueSlug() { return uniqueSlug; }
    public void setUniqueSlug(String uniqueSlug) { this.uniqueSlug = uniqueSlug; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public String getAddress() { return address; }
    public void setAddress(String address) { this.address = address; }

    public String getContactEmail() { return contactEmail; }
    public void setContactEmail(String contactEmail) { this.contactEmail = contactEmail; }

    public String getContactPhone() { return contactPhone; }
    public void setContactPhone(String contactPhone) { this.contactPhone = contactPhone; }

    public String getProspectusText() { return prospectusText; }
    public void setProspectusText(String prospectusText) { this.prospectusText = prospectusText; }

    public String getProspectusPdfBase64() { return prospectusPdfBase64; }
    public void setProspectusPdfBase64(String prospectusPdfBase64) { this.prospectusPdfBase64 = prospectusPdfBase64; }

    public String getProspectusFileName() { return prospectusFileName; }
    public void setProspectusFileName(String prospectusFileName) { this.prospectusFileName = prospectusFileName; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public LocalDateTime getUpdatedAt() { return updatedAt; }
    public void setUpdatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; }

    public List<User> getUsers() { return users; }
    public void setUsers(List<User> users) { this.users = users; }

    public List<Course> getCourses() { return courses; }
    public void setCourses(List<Course> courses) { this.courses = courses; }

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        updatedAt = LocalDateTime.now();
    }

    @PreUpdate
    protected void onUpdate() {
        updatedAt = LocalDateTime.now();
    }

    public static CollegeBuilder builder() {
        return new CollegeBuilder();
    }

    public static class CollegeBuilder {
        private Long id;
        private String name;
        private String uniqueSlug;
        private String description;
        private String address;
        private String contactEmail;
        private String contactPhone;
        private String prospectusText;
        private String prospectusPdfBase64;
        private String prospectusFileName;
        private LocalDateTime createdAt;
        private LocalDateTime updatedAt;
        private List<User> users = new ArrayList<>();
        private List<Course> courses = new ArrayList<>();

        public CollegeBuilder id(Long id) { this.id = id; return this; }
        public CollegeBuilder name(String name) { this.name = name; return this; }
        public CollegeBuilder uniqueSlug(String uniqueSlug) { this.uniqueSlug = uniqueSlug; return this; }
        public CollegeBuilder description(String description) { this.description = description; return this; }
        public CollegeBuilder address(String address) { this.address = address; return this; }
        public CollegeBuilder contactEmail(String contactEmail) { this.contactEmail = contactEmail; return this; }
        public CollegeBuilder contactPhone(String contactPhone) { this.contactPhone = contactPhone; return this; }
        public CollegeBuilder prospectusText(String prospectusText) { this.prospectusText = prospectusText; return this; }
        public CollegeBuilder prospectusPdfBase64(String prospectusPdfBase64) { this.prospectusPdfBase64 = prospectusPdfBase64; return this; }
        public CollegeBuilder prospectusFileName(String prospectusFileName) { this.prospectusFileName = prospectusFileName; return this; }
        public CollegeBuilder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }
        public CollegeBuilder updatedAt(LocalDateTime updatedAt) { this.updatedAt = updatedAt; return this; }
        public CollegeBuilder users(List<User> users) { this.users = users; return this; }
        public CollegeBuilder courses(List<Course> courses) { this.courses = courses; return this; }

        public College build() {
            return new College(id, name, uniqueSlug, description, address, contactEmail, contactPhone, prospectusText, prospectusPdfBase64, prospectusFileName, createdAt, updatedAt, users, courses);
        }
    }
}
