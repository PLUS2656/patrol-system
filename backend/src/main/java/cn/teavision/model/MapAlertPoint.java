package cn.teavision.model;

import jakarta.persistence.*;
import java.math.BigDecimal;
import java.time.LocalDateTime;

@Entity
@Table(name="map_alert_point")
public class MapAlertPoint {
 @Id @GeneratedValue(strategy=GenerationType.IDENTITY) private Long id;
 @Column(name="plot_id") private Long plotId;
 @Column(nullable=false) private String name;
 @Column(nullable=false) private String type;
 @Column(nullable=false,precision=6,scale=3) private BigDecimal x;
 @Column(nullable=false,precision=6,scale=3) private BigDecimal y;
 @Column(name="created_at",insertable=false,updatable=false) private LocalDateTime createdAt;
 public Long getId(){return id;} public Long getPlotId(){return plotId;} public void setPlotId(Long v){plotId=v;}
 public String getName(){return name;} public void setName(String v){name=v;} public String getType(){return type;} public void setType(String v){type=v;}
 public BigDecimal getX(){return x;} public void setX(BigDecimal v){x=v;} public BigDecimal getY(){return y;} public void setY(BigDecimal v){y=v;}
 public LocalDateTime getCreatedAt(){return createdAt;}
}
