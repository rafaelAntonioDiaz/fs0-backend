-- ============================================================
-- FS-0 §5.1 — PostgreSQL minimal schema (16 tables)
-- UUID en: tenant, asset, well, data_asset, scene_definition, facility, pipeline
-- bigserial en el resto (regla §5.1 Q9)
-- ============================================================

-- 1. tenant
CREATE TABLE tenant (
    id          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    name        VARCHAR(255) NOT NULL,
    plan        VARCHAR(50)  NOT NULL DEFAULT 'pilot',
    created_at  TIMESTAMPTZ  NOT NULL DEFAULT now()
);

-- 2. user (reservado en PG → quoted)
CREATE TABLE "user" (
    id             BIGSERIAL PRIMARY KEY,
    tenant_id      UUID NOT NULL REFERENCES tenant(id) ON DELETE CASCADE,
    email          VARCHAR(255) NOT NULL,
    password_hash  VARCHAR(255) NOT NULL,
    roles          TEXT[] NOT NULL DEFAULT '{}',
    created_at     TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (tenant_id, email)
);

-- 3. asset (extendido §4.4)
CREATE TABLE asset (
    id                       UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id                UUID NOT NULL REFERENCES tenant(id) ON DELETE CASCADE,
    name                     VARCHAR(255) NOT NULL,
    type                     VARCHAR(50)  NOT NULL,
    location                 VARCHAR(255),
    business_unit            VARCHAR(255),
    timezone                 VARCHAR(64)  NOT NULL DEFAULT 'America/Bogota',
    lift_type                VARCHAR(50),
    tubing                   NUMERIC(10,4),
    depth                    NUMERIC(10,4),
    reservoir_pressure       NUMERIC(12,4),
    pi                       NUMERIC(12,6),
    glr                      NUMERIC(12,6),
    vs_azimuth               NUMERIC(8,4),
    -- §4.4 coordenadas
    coordinate_mode          VARCHAR(16) NOT NULL DEFAULT 'relative'
        CHECK (coordinate_mode IN ('absolute','relative')),
    origin_lat               DOUBLE PRECISION,
    origin_lon               DOUBLE PRECISION,
    origin_elevation         NUMERIC(10,4),
    crs                      VARCHAR(32) NOT NULL DEFAULT 'EPSG:9377',
    default_azimuth_reference VARCHAR(16) NOT NULL DEFAULT 'grid'
        CHECK (default_azimuth_reference IN ('grid','true')),
    declination              NUMERIC(8,4) DEFAULT 0,
    convergence              NUMERIC(8,4) DEFAULT 0,
    unit_system_display      VARCHAR(16) NOT NULL DEFAULT 'field'
        CHECK (unit_system_display IN ('field','metric')),
    vertical_datum_default   VARCHAR(16) NOT NULL DEFAULT 'KB'
        CHECK (vertical_datum_default IN ('KB','MSL','GL')),
    water_depth              NUMERIC(10,4),
    created_at               TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 4. well (§4.4)
CREATE TABLE well (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    asset_id           UUID NOT NULL REFERENCES asset(id) ON DELETE CASCADE,
    uwi_api            VARCHAR(20) NOT NULL,
    name               VARCHAR(255) NOT NULL,
    status             VARCHAR(32) NOT NULL DEFAULT 'active',
    lift_type          VARCHAR(50),
    depth              NUMERIC(10,4),
    kb_elevation       NUMERIC(10,4) NOT NULL DEFAULT 0,
    water_depth        NUMERIC(10,4),
    position_rel_x     NUMERIC(12,4),
    position_rel_y     NUMERIC(12,4),
    position_rel_z     NUMERIC(12,4),
    azimuth_reference  VARCHAR(16) NOT NULL DEFAULT 'grid'
        CHECK (azimuth_reference IN ('grid','true')),
    created_at         TIMESTAMPTZ NOT NULL DEFAULT now(),
    UNIQUE (asset_id, uwi_api)
);

-- 5. data_asset
CREATE TABLE data_asset (
    id           UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    tenant_id    UUID NOT NULL REFERENCES tenant(id) ON DELETE CASCADE,
    asset_id     UUID NOT NULL REFERENCES asset(id) ON DELETE CASCADE,
    type         VARCHAR(64) NOT NULL,
    version      VARCHAR(32) NOT NULL,
    uri          TEXT NOT NULL,
    sha256       CHAR(64),
    linaje_json  JSONB,
    depth_frame  VARCHAR(32),
    datum        VARCHAR(16),
    owner_id     BIGINT REFERENCES "user"(id),
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 6. scene_definition (§4.3)
CREATE TABLE scene_definition (
    id                          UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    asset_id                    UUID NOT NULL REFERENCES asset(id) ON DELETE CASCADE,
    scene_version               VARCHAR(16) NOT NULL DEFAULT 'v1',
    layers_json                 JSONB NOT NULL DEFAULT '{}',
    camera_pose_json            JSONB NOT NULL DEFAULT '{}',
    time_cursor                 TIMESTAMPTZ,
    colormap                    JSONB NOT NULL DEFAULT '{}',
    physics_scale               NUMERIC(6,4) NOT NULL DEFAULT 1.0,
    facility_position_json      JSONB NOT NULL DEFAULT '{"x":0,"y":0,"z":0}',
    production_animation_mode   VARCHAR(16) NOT NULL DEFAULT 'surface'
        CHECK (production_animation_mode IN ('surface','subsurface','both')),
    live_poll_interval_s        INTEGER NOT NULL DEFAULT 5
        CHECK (live_poll_interval_s BETWEEN 1 AND 300),
    animation_speed             NUMERIC(6,4) NOT NULL DEFAULT 1.0,
    is_public                   BOOLEAN NOT NULL DEFAULT FALSE,
    share_token_hash            VARCHAR(128),
    created_at                  TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 7. scene_binding
CREATE TABLE scene_binding (
    id            BIGSERIAL PRIMARY KEY,
    scene_id      UUID NOT NULL REFERENCES scene_definition(id) ON DELETE CASCADE,
    element_type  VARCHAR(64) NOT NULL,
    element_id    VARCHAR(128) NOT NULL,
    binding_json  JSONB NOT NULL DEFAULT '{}'
);

-- 8. scene_share_token (§4.10)
CREATE TABLE scene_share_token (
    id          BIGSERIAL PRIMARY KEY,
    scene_id    UUID NOT NULL REFERENCES scene_definition(id) ON DELETE CASCADE,
    token_hash  VARCHAR(128) NOT NULL UNIQUE,
    expires_at  TIMESTAMPTZ NOT NULL,
    scope       VARCHAR(32) NOT NULL DEFAULT 'read',
    created_at  TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 9. sse_ticket (Q14)
CREATE TABLE sse_ticket (
    id           BIGSERIAL PRIMARY KEY,
    user_id      BIGINT NOT NULL REFERENCES "user"(id) ON DELETE CASCADE,
    tenant_id    UUID   NOT NULL REFERENCES tenant(id) ON DELETE CASCADE,
    ticket_hash  VARCHAR(128) NOT NULL UNIQUE,
    expires_at   TIMESTAMPTZ NOT NULL,
    used_at      TIMESTAMPTZ,
    created_at   TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 10. facility_type (RF-30)
CREATE TABLE facility_type (
    id           BIGSERIAL PRIMARY KEY,
    code         VARCHAR(64) NOT NULL UNIQUE,
    name         VARCHAR(255) NOT NULL,
    schema_json  JSONB NOT NULL DEFAULT '{}',
    is_core      BOOLEAN NOT NULL DEFAULT FALSE
);

-- 11. equipment_type (RF-30)
CREATE TABLE equipment_type (
    id           BIGSERIAL PRIMARY KEY,
    code         VARCHAR(64) NOT NULL UNIQUE,
    name         VARCHAR(255) NOT NULL,
    schema_json  JSONB NOT NULL DEFAULT '{}',
    is_core      BOOLEAN NOT NULL DEFAULT FALSE
);

-- 12. facility (RF-30)
CREATE TABLE facility (
    id                 UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    asset_id           UUID NOT NULL REFERENCES asset(id) ON DELETE CASCADE,
    facility_type_id   BIGINT NOT NULL REFERENCES facility_type(id),
    name               VARCHAR(255) NOT NULL,
    position_rel_x     NUMERIC(12,4),
    position_rel_y     NUMERIC(12,4),
    position_rel_z     NUMERIC(12,4),
    crs                VARCHAR(32),
    metadata_json      JSONB NOT NULL DEFAULT '{}',
    created_at         TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 13. equipment (RF-30)
CREATE TABLE equipment (
    id                 BIGSERIAL PRIMARY KEY,
    facility_id        UUID NOT NULL REFERENCES facility(id) ON DELETE CASCADE,
    equipment_type_id  BIGINT NOT NULL REFERENCES equipment_type(id),
    name               VARCHAR(255) NOT NULL,
    position_rel_x     NUMERIC(12,4),
    position_rel_y     NUMERIC(12,4),
    position_rel_z     NUMERIC(12,4),
    metadata_json      JSONB NOT NULL DEFAULT '{}'
);

-- 14. equipment_component (RF-30)
CREATE TABLE equipment_component (
    id              BIGSERIAL PRIMARY KEY,
    equipment_id    BIGINT NOT NULL REFERENCES equipment(id) ON DELETE CASCADE,
    component_type  VARCHAR(64) NOT NULL,
    transform_json  JSONB NOT NULL DEFAULT '{}',
    metadata_json   JSONB NOT NULL DEFAULT '{}'
);

-- 15. pipeline (RF-30)
CREATE TABLE pipeline (
    id              UUID PRIMARY KEY DEFAULT gen_random_uuid(),
    asset_id        UUID NOT NULL REFERENCES asset(id) ON DELETE CASCADE,
    from_node_type  VARCHAR(32) NOT NULL,
    from_node_id    VARCHAR(128) NOT NULL,
    to_node_id      VARCHAR(128) NOT NULL,
    path_json       JSONB NOT NULL DEFAULT '[]',
    phase           VARCHAR(16),
    metadata_json   JSONB NOT NULL DEFAULT '{}',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- 16. generation_run (RF-29)
CREATE TABLE generation_run (
    id              BIGSERIAL PRIMARY KEY,
    model_id        VARCHAR(64) NOT NULL,
    model_version   VARCHAR(32) NOT NULL,
    seed            BIGINT,
    simulated_from  TIMESTAMPTZ NOT NULL,
    simulated_to    TIMESTAMPTZ NOT NULL,
    status          VARCHAR(32) NOT NULL DEFAULT 'pending',
    created_at      TIMESTAMPTZ NOT NULL DEFAULT now()
);

-- Índices para filtro multi-tenant y lookups calientes
CREATE INDEX idx_user_tenant          ON "user"(tenant_id);
CREATE INDEX idx_asset_tenant         ON asset(tenant_id);
CREATE INDEX idx_well_asset           ON well(asset_id);
CREATE INDEX idx_data_asset_tenant    ON data_asset(tenant_id);
CREATE INDEX idx_data_asset_asset     ON data_asset(asset_id);
CREATE INDEX idx_scene_definition_asset ON scene_definition(asset_id);
CREATE INDEX idx_sse_ticket_expires   ON sse_ticket(expires_at);
CREATE INDEX idx_scene_share_token_expires ON scene_share_token(expires_at);
