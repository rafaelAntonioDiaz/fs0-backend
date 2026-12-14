package com.geopetrolitixai.fs0.domain;

import jakarta.persistence.*;
import java.util.UUID;
import org.hibernate.annotations.JdbcTypeCode;
import org.hibernate.type.SqlTypes;

@Entity
@Table(name = "scene_binding")
public class SceneBinding {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    private Long id;

    @Column(name = "scene_id", nullable = false, columnDefinition = "uuid")
    private UUID sceneId;

    @Column(name = "element_type", nullable = false)
    private String elementType;

    @Column(name = "element_id", nullable = false)
    private String elementId;

    @JdbcTypeCode(SqlTypes.JSON)
    @Column(name = "binding_json", nullable = false, columnDefinition = "jsonb")
    private String bindingJson = "{}";

    public Long getId() { return id; }
    public void setId(Long id) { this.id = id; }

    public UUID getSceneId() { return sceneId; }
    public void setSceneId(UUID sceneId) { this.sceneId = sceneId; }

    public String getElementType() { return elementType; }
    public void setElementType(String elementType) { this.elementType = elementType; }

    public String getElementId() { return elementId; }
    public void setElementId(String elementId) { this.elementId = elementId; }

    public String getBindingJson() { return bindingJson; }
    public void setBindingJson(String bindingJson) { this.bindingJson = bindingJson; }
}