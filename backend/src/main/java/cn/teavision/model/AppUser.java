package cn.teavision.model;
import jakarta.persistence.*; import java.time.LocalDateTime;
@Entity @Table(name="app_user") public class AppUser {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(nullable=false,unique=true,length=50) private String username;
 @Column(name="password_hash",nullable=false,length=100) private String passwordHash;
 @Column(name="display_name",nullable=false,length=50) private String displayName;
 @Column(name="session_token",unique=true,length=80) private String sessionToken;
 @Column(name="created_at",nullable=false) private LocalDateTime createdAt=LocalDateTime.now();
 public Long getId(){return id;} public String getUsername(){return username;} public void setUsername(String v){username=v;} public String getPasswordHash(){return passwordHash;} public void setPasswordHash(String v){passwordHash=v;} public String getDisplayName(){return displayName;} public void setDisplayName(String v){displayName=v;} public String getSessionToken(){return sessionToken;} public void setSessionToken(String v){sessionToken=v;}
}
