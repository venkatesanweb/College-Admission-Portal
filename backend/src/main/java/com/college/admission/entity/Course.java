package com.college.admission.entity;

import jakarta.persistence.*;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.List;

@Entity
@Table(name = "courses")
public class Course {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(nullable = false, unique = true)
    private String name;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "college_id")
    private College college;

    @Column(length = 1000)
    private String description;

    @Column(nullable = false)
    private Integer totalSeats;

    @Column(nullable = false)
    private Integer availableSeats;

    private String duration;

    private Double fees;

    @Column(name = "created_at")
    private LocalDateTime createdAt;

    private String department;

    @OneToMany(mappedBy = "course", cascade = CascadeType.ALL)
    private List<Application> applications = new ArrayList<>();

    public Course() {}

    public Course(Long id, String name, College college, String description, Integer totalSeats, Integer availableSeats, String duration, Double fees, LocalDateTime createdAt, String department, List<Application> applications) {
        this.id = id;
        this.name = name;
        this.college = college;
        this.description = description;
        this.totalSeats = totalSeats;
        this.availableSeats = availableSeats;
        this.duration = duration;
        this.fees = fees;
        this.createdAt = createdAt;
        this.department = department;
        this.applications = applications != null ? applications : new ArrayList<>();
    }

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public String getName() { return name; }
    public void setName(String name) { this.name = name; }

    public College getCollege() { return college; }
    public void setCollege(College college) { this.college = college; }

    public String getDescription() { return description; }
    public void setDescription(String description) { this.description = description; }

    public Integer getTotalSeats() { return totalSeats; }
    public void setTotalSeats(Integer totalSeats) { this.totalSeats = totalSeats; }

    public Integer getAvailableSeats() { return availableSeats; }
    public void setAvailableSeats(Integer availableSeats) { this.availableSeats = availableSeats; }

    public String getDuration() { return duration; }
    public void setDuration(String duration) { this.duration = duration; }

    public Double getFees() { return fees; }
    public void setFees(Double fees) { this.fees = fees; }

    public LocalDateTime getCreatedAt() { return createdAt; }
    public void setCreatedAt(LocalDateTime createdAt) { this.createdAt = createdAt; }

    public String getDepartment() { return department; }
    public void setDepartment(String department) { this.department = department; }

    public List<Application> getApplications() { return applications; }
    public void setApplications(List<Application> applications) { this.applications = applications; }

    public String getCollegeName() {
        return college != null ? college.getName() : null;
    }

    @PrePersist
    protected void onCreate() {
        createdAt = LocalDateTime.now();
        if (availableSeats == null) {
            availableSeats = totalSeats;
        }
    }

    public static CourseBuilder builder() {
        return new CourseBuilder();
    }

    public static class CourseBuilder {
        private Long id;
        private String name;
        private College college;
        private String description;
        private Integer totalSeats;
        private Integer availableSeats;
        private String duration;
        private Double fees;
        private LocalDateTime createdAt;
        private String department;
        private List<Application> applications = new ArrayList<>();

        public CourseBuilder id(Long id) { this.id = id; return this; }
        public CourseBuilder name(String name) { this.name = name; return this; }
        public CourseBuilder college(College college) { this.college = college; return this; }
        public CourseBuilder description(String description) { this.description = description; return this; }
        public CourseBuilder totalSeats(Integer totalSeats) { this.totalSeats = totalSeats; return this; }
        public CourseBuilder availableSeats(Integer availableSeats) { this.availableSeats = availableSeats; return this; }
        public CourseBuilder duration(String duration) { this.duration = duration; return this; }
        public CourseBuilder fees(Double fees) { this.fees = fees; return this; }
        public CourseBuilder createdAt(LocalDateTime createdAt) { this.createdAt = createdAt; return this; }
        public CourseBuilder department(String department) { this.department = department; return this; }
        public CourseBuilder applications(List<Application> applications) { this.applications = applications; return this; }

        public Course build() {
            return new Course(id, name, college, description, totalSeats, availableSeats, duration, fees, createdAt, department, applications);
        }
    }
}
