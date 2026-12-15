package com.geopetrolitixai.fs0.arrow;

import com.geopetrolitixai.fs0.dto.FrameDtos.Point;
import com.geopetrolitixai.fs0.dto.FrameDtos.SeriesDto;
import org.apache.arrow.memory.BufferAllocator;
import org.apache.arrow.memory.RootAllocator;
import org.apache.arrow.vector.BigIntVector;
import org.apache.arrow.vector.Float8Vector;
import org.apache.arrow.vector.VarCharVector;
import org.apache.arrow.vector.VectorSchemaRoot;
import org.apache.arrow.vector.ipc.ArrowStreamWriter;
import org.apache.arrow.vector.types.FloatingPointPrecision;
import org.apache.arrow.vector.types.pojo.ArrowType;
import org.apache.arrow.vector.types.pojo.Field;
import org.apache.arrow.vector.types.pojo.FieldType;
import org.apache.arrow.vector.types.pojo.Schema;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.nio.channels.Channels;
import java.nio.charset.StandardCharsets;
import java.util.List;

public final class ArrowFrameEncoder {
    private ArrowFrameEncoder() {}

    private static final Schema SCHEMA = new Schema(List.of(
            new Field("well_id",   FieldType.nullable(new ArrowType.Utf8()), null),
            new Field("well_name", FieldType.nullable(new ArrowType.Utf8()), null),
            new Field("metric",    FieldType.nullable(new ArrowType.Utf8()), null),
            new Field("unit",      FieldType.nullable(new ArrowType.Utf8()), null),
            new Field("ts",        FieldType.nullable(new ArrowType.Int(64, true)), null),
            new Field("value",     FieldType.nullable(
                    new ArrowType.FloatingPoint(FloatingPointPrecision.DOUBLE)), null)
    ));

    public static byte[] encode(List<SeriesDto> series) throws IOException {
        int totalRows = series.stream().mapToInt(s -> s.points().size()).sum();

        try (BufferAllocator allocator = new RootAllocator(Long.MAX_VALUE);
             VectorSchemaRoot root = VectorSchemaRoot.create(SCHEMA, allocator)) {

            VarCharVector wellId   = (VarCharVector) root.getVector("well_id");
            VarCharVector wellName = (VarCharVector) root.getVector("well_name");
            VarCharVector metric   = (VarCharVector) root.getVector("metric");
            VarCharVector unit     = (VarCharVector) root.getVector("unit");
            BigIntVector  ts       = (BigIntVector)  root.getVector("ts");
            Float8Vector  value    = (Float8Vector)  root.getVector("value");

            wellId.allocateNew();
            wellName.allocateNew();
            metric.allocateNew();
            unit.allocateNew();
            ts.allocateNew(Math.max(totalRows, 1));
            value.allocateNew(Math.max(totalRows, 1));

            int row = 0;
            for (SeriesDto s : series) {
                byte[] wid   = s.wellId().getBytes(StandardCharsets.UTF_8);
                byte[] wname = s.wellName().getBytes(StandardCharsets.UTF_8);
                byte[] met   = s.metric().getBytes(StandardCharsets.UTF_8);
                byte[] u     = s.unit().getBytes(StandardCharsets.UTF_8);
                for (Point p : s.points()) {
                    wellId.setSafe(row, wid);
                    wellName.setSafe(row, wname);
                    metric.setSafe(row, met);
                    unit.setSafe(row, u);
                    ts.setSafe(row, p.ts());
                    value.setSafe(row, p.value());
                    row++;
                }
            }
            root.setRowCount(totalRows);

            ByteArrayOutputStream out = new ByteArrayOutputStream();
            try (ArrowStreamWriter writer = new ArrowStreamWriter(
                    root, null, Channels.newChannel(out))) {
                writer.start();
                if (totalRows > 0) writer.writeBatch();
                writer.end();
            }
            return out.toByteArray();
        }
    }
}