package com.integralab.missions.scenario;

import com.fasterxml.jackson.annotation.JsonIgnore;
import jakarta.persistence.*;
import java.util.UUID;

@Entity
@Table(name = "simulation_nodes")
public class SimulationNode {

    @Id
    @GeneratedValue(strategy = GenerationType.UUID)
    private UUID id;

    @ManyToOne(fetch = FetchType.LAZY)
    @JoinColumn(name = "scenario_id", nullable = false)
    private MissionScenario scenario;

    @Column(name = "node_key", nullable = false)
    private String nodeKey;

    @Column(nullable = false)
    private String label;

    @Column(name = "label_en")
    private String labelEn;

    @Column(name = "node_type", nullable = false)
    private String nodeType;

    @Column
    private String description;

    @Column(name = "description_en", columnDefinition = "TEXT")
    private String descriptionEn;

    @Transient
    private String currentLocale = "pt-BR";

    @Column(name = "position_x", nullable = false)
    private int positionX = 0;

    @Column(name = "position_y", nullable = false)
    private int positionY = 0;

    // Getters and Setters
    public UUID getId() { return id; }
    public void setId(UUID id) { this.id = id; }
    @JsonIgnore
    public MissionScenario getScenario() { return scenario; }
    public void setScenario(MissionScenario scenario) { this.scenario = scenario; }
    public String getNodeKey() { return nodeKey; }
    public void setNodeKey(String nodeKey) { this.nodeKey = nodeKey; }
    public String getLabel() {
        if (currentLocale != null && currentLocale.startsWith("en") && labelEn != null && !labelEn.isBlank()) return labelEn;
        return label;
    }
    public void setLabel(String label) { this.label = label; }
    public String getLabelEn() { return labelEn; }
    public void setLabelEn(String labelEn) { this.labelEn = labelEn; }
    public String getNodeType() { return nodeType; }
    public void setNodeType(String nodeType) { this.nodeType = nodeType; }
    public String getDescription() {
        if (currentLocale != null && currentLocale.startsWith("en") && descriptionEn != null && !descriptionEn.isBlank()) return descriptionEn;
        return description;
    }
    public void setDescription(String description) { this.description = description; }
    public String getDescriptionEn() { return descriptionEn; }
    public void setDescriptionEn(String descriptionEn) { this.descriptionEn = descriptionEn; }
    public int getPositionX() { return positionX; }
    public void setPositionX(int positionX) { this.positionX = positionX; }
    public int getPositionY() { return positionY; }
    public void setPositionY(int positionY) { this.positionY = positionY; }
    public void setLocale(String locale) { this.currentLocale = locale; }
}
