package com.geopetrolitixai.fs0.config;

import com.geopetrolitixai.fs0.domain.*;
import com.geopetrolitixai.fs0.repository.*;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.boot.CommandLineRunner;
import org.springframework.context.annotation.Profile;
import org.springframework.security.crypto.password.PasswordEncoder;
import org.springframework.stereotype.Component;
import org.springframework.transaction.annotation.Transactional;

import java.math.BigDecimal;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;

@Component
@Profile("dev")
public class DataSeeder implements CommandLineRunner {

    private static final Logger log = LoggerFactory.getLogger(DataSeeder.class);

    public static final UUID DEMO_TENANT_ID = UUID.fromString("00000000-0000-0000-0000-000000000001");
    public static final UUID DEMO_ASSET_ID  = UUID.fromString("00000000-0000-0000-0000-000000000002");

    private final TenantRepository tenants;
    private final UserRepository users;
    private final AssetRepository assets;
    private final WellRepository wells;
    private final PasswordEncoder passwordEncoder;

    private final FacilityTypeRepository facilityTypes;
    private final EquipmentTypeRepository equipmentTypes;
    private final FacilityRepository facilities;
    private final EquipmentRepository equipmentRepo;
    private final EquipmentComponentRepository components;
    private final PipelineRepository pipelines;

    public DataSeeder(TenantRepository tenants, UserRepository users,
                      AssetRepository assets, WellRepository wells,
                      FacilityTypeRepository facilityTypes,
                      EquipmentTypeRepository equipmentTypes,
                      FacilityRepository facilities,
                      EquipmentRepository equipmentRepo,
                      EquipmentComponentRepository components,
                      PipelineRepository pipelines,
                      PasswordEncoder passwordEncoder) {
        this.tenants = tenants;
        this.users = users;
        this.assets = assets;
        this.wells = wells;
        this.facilityTypes = facilityTypes;
        this.equipmentTypes = equipmentTypes;
        this.facilities = facilities;
        this.equipmentRepo = equipmentRepo;
        this.components = components;
        this.pipelines = pipelines;
        this.passwordEncoder = passwordEncoder;
    }

    @Override
    @Transactional
    public void run(String... args) {
        if (tenants.existsById(DEMO_TENANT_ID)) {
            log.info("Seed FS-0 ya aplicado (tenant={})", DEMO_TENANT_ID);
        } else {
            Tenant t = new Tenant();
            t.setId(DEMO_TENANT_ID);
            t.setName("Geo Petro Litix Demo");
            t.setPlan("pilot");
            Tenant savedTenant = tenants.save(t);

            User u = new User();
            u.setTenant(savedTenant);
            u.setEmail("admin@fs0.local");
            u.setPasswordHash(passwordEncoder.encode("admin123"));
            u.setRoles(List.of("ROLE_ADMIN", "ROLE_USER"));
            users.save(u);

            Asset a = new Asset();
            a.setId(DEMO_ASSET_ID);
            a.setTenant(savedTenant);
            a.setName("ACTIVO-PILOTO-01");
            a.setType("offshore");
            a.setLocation("Costa afuera — Caribe colombiano");
            a.setBusinessUnit("BU-Offshore");
            a.setTimezone("America/Bogota");
            a.setLiftType("mixed");
            a.setCoordinateMode("relative");
            a.setOriginLat(10.5);
            a.setOriginLon(-75.3);
            a.setOriginElevation(BigDecimal.ZERO);
            a.setCrs("EPSG:9377");
            a.setDefaultAzimuthReference("grid");
            a.setUnitSystemDisplay("field");
            a.setVerticalDatumDefault("KB");
            a.setWaterDepth(new BigDecimal("120.5"));
            Asset savedAsset = assets.save(a);

            for (int i = 1; i <= 5; i++) {
                Well w = new Well();
                w.setAsset(savedAsset);
                w.setUwiApi("UWI-API-DEMO-" + i);
                w.setName("POZO-" + i);
                w.setStatus("active");
                w.setLiftType(i % 2 == 0 ? "ESP" : "bombeo_mecanico");
                w.setDepth(new BigDecimal(2000 + i * 100));
                w.setKbElevation(new BigDecimal("25.0"));
                w.setWaterDepth(new BigDecimal("120.5"));
                w.setPositionRelX(new BigDecimal(i * 100));
                w.setPositionRelY(new BigDecimal(i * 50));
                w.setPositionRelZ(BigDecimal.ZERO);
                w.setAzimuthReference("grid");
                wells.save(w);
            }

            log.info("Seed FS-0 aplicado: tenant={}, asset={}, 5 pozos, user=admin@fs0.local/admin123",
                    DEMO_TENANT_ID, DEMO_ASSET_ID);
        }

        // Siempre: seed del catálogo de superficie (idempotente internamente)
        Asset demoAsset = assets.findById(DEMO_ASSET_ID)
                .orElseThrow(() -> new IllegalStateException(
                        "Demo asset not found: " + DEMO_ASSET_ID));
        seedSurfaceCatalog(demoAsset);
    }

    private void seedSurfaceCatalog(Asset asset) {
        if (facilityTypes.findByCode("manifold").isPresent()) {
            log.info("Catálogo de superficie ya aplicado");
            return;
        }

        FacilityType manifoldT  = newFacilityType("manifold", "Production Manifold");
        FacilityType separatorT = newFacilityType("separator", "3-Phase Separator");
        FacilityType oilTankT   = newFacilityType("oil_tank", "Oil Storage Tank");
        FacilityType waterTankT = newFacilityType("water_tank", "Water Storage Tank");
        FacilityType flareT     = newFacilityType("flare", "Gas Flare Stack");
        facilityTypes.saveAll(List.of(manifoldT, separatorT, oilTankT, waterTankT, flareT));

        Facility manifold  = newFacility(asset, manifoldT,  "Manifold Principal",    300,    0);
        Facility separator = newFacility(asset, separatorT, "Separador Trifásico",   300, -150);
        Facility oilTank   = newFacility(asset, oilTankT,   "Tanque de Crudo",       150, -250);
        Facility waterTank = newFacility(asset, waterTankT, "Tanque de Agua",        450, -250);
        Facility flare     = newFacility(asset, flareT,     "Tea (Gas)",             300, -350);
        facilities.saveAll(List.of(manifold, separator, oilTank, waterTank, flare));

        // 5 wells → manifold
        List<Well> assetWells = wells.findByAssetId(asset.getId());
        for (Well w : assetWells) {
            savePipeline(asset, "well", w.getId().toString(), manifold.getId().toString(), "oil");
        }
        // manifold → separator
        savePipeline(asset, "facility", manifold.getId().toString(), separator.getId().toString(), "mixed");
        // separator → oil tank
        savePipeline(asset, "facility", separator.getId().toString(), oilTank.getId().toString(), "oil");
        // separator → water tank
        savePipeline(asset, "facility", separator.getId().toString(), waterTank.getId().toString(), "water");
        // separator → flare
        savePipeline(asset, "facility", separator.getId().toString(), flare.getId().toString(), "gas");

        log.info("Catálogo de superficie aplicado: 5 facility_type, 5 facility, {} pipelines", assetWells.size() + 4);
    }

    private Facility newFacility(Asset asset, FacilityType type, String name, double x, double y) {
        Facility f = new Facility();
        f.setAsset(asset);
        f.setFacilityType(type);
        f.setName(name);
        f.setPositionRelX(BigDecimal.valueOf(x));
        f.setPositionRelY(BigDecimal.valueOf(y));
        f.setPositionRelZ(BigDecimal.ZERO);
        f.setCrs(asset.getCrs());
        f.setMetadataJson("{}");
        return facilities.save(f);
    }

    private void savePipeline(Asset asset, String fromType, String fromId, String toId, String phase) {
        Pipeline p = new Pipeline();
        p.setAsset(asset);
        p.setFromNodeType(fromType);
        p.setFromNodeId(fromId);
        p.setToNodeId(toId);
        p.setPathJson("[]");
        p.setPhase(phase);
        p.setMetadataJson("{}");
        pipelines.save(p);
    }
    private FacilityType newFacilityType(String code, String name) {
        FacilityType t = new FacilityType();
        t.setCode(code);
        t.setName(name);
        t.setSchemaJson("{}");
        t.setIsCore(true);
        return t;
    }

    private EquipmentType newEquipmentType(String code, String name) {
        EquipmentType t = new EquipmentType();
        t.setCode(code);
        t.setName(name);
        t.setSchemaJson("{}");
        t.setIsCore(true);
        return t;
    }

    private void saveComponent(Equipment eq, String type, String transformJson) {
        EquipmentComponent c = new EquipmentComponent();
        c.setEquipment(eq);
        c.setComponentType(type);
        c.setTransformJson(transformJson);
        c.setMetadataJson("{}");
        components.save(c);
    }
}