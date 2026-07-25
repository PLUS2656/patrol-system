package cn.teavision.model;

import jakarta.persistence.*;
import java.time.LocalDateTime;

@Entity
@Table(name="alert_record")
public class AlertRecord {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(name="task_id",nullable=false) private Long taskId;
 @Column(name="plot_id",nullable=false) private Long plotId;
 @Column(name="evidence_image_id") private Long evidenceImageId;
 @Column(name="alert_type",nullable=false,length=50) private String alertType;
 @Column(name="risk_level",nullable=false,length=20) private String riskLevel="MEDIUM";
 @Column(length=500) private String description;
 @Column(name="source_type",nullable=false,length=30) private String sourceType="MANUAL";
 @Column(name="review_status",nullable=false,length=30) private String reviewStatus="PENDING";
 @Column(name="review_result",length=50) private String reviewResult;
 @Column(name="reviewer_name",length=50) private String reviewerName;
 @Column(name="review_note",length=500) private String reviewNote;
 @Column(name="reviewed_at") private LocalDateTime reviewedAt;
 @Column(name="created_at",insertable=false,updatable=false) private LocalDateTime createdAt;
 public Long getId(){return id;} public Long getTaskId(){return taskId;} public void setTaskId(Long v){taskId=v;}
 public Long getPlotId(){return plotId;} public void setPlotId(Long v){plotId=v;} public Long getEvidenceImageId(){return evidenceImageId;} public void setEvidenceImageId(Long v){evidenceImageId=v;}
 public String getAlertType(){return alertType;} public void setAlertType(String v){alertType=v;} public String getRiskLevel(){return riskLevel;} public void setRiskLevel(String v){riskLevel=v;}
 public String getDescription(){return description;} public void setDescription(String v){description=v;} public String getSourceType(){return sourceType;} public void setSourceType(String v){sourceType=v;}
 public String getReviewStatus(){return reviewStatus;} public void setReviewStatus(String v){reviewStatus=v;} public String getReviewResult(){return reviewResult;} public void setReviewResult(String v){reviewResult=v;}
 public String getReviewerName(){return reviewerName;} public void setReviewerName(String v){reviewerName=v;} public String getReviewNote(){return reviewNote;} public void setReviewNote(String v){reviewNote=v;}
 public LocalDateTime getReviewedAt(){return reviewedAt;} public void setReviewedAt(LocalDateTime v){reviewedAt=v;} public LocalDateTime getCreatedAt(){return createdAt;}
}
