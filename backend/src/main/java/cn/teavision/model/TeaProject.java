package cn.teavision.model;
import jakarta.persistence.*;
import java.time.LocalDateTime;
@Entity @Table(name="tea_project") public class TeaProject {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false) private String name;
 @Column(nullable=false) private String location;
 @Column(name="created_at",insertable=false,updatable=false) private LocalDateTime createdAt;
 public Long getId(){return id;} public String getName(){return name;} public void setName(String v){name=v;}
 public String getLocation(){return location;} public void setLocation(String v){location=v;} public LocalDateTime getCreatedAt(){return createdAt;}
}
