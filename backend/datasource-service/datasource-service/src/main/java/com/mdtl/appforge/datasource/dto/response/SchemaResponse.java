package com.mdtl.appforge.datasource.dto.response;

import java.util.List;

public record SchemaResponse(List<TableInfo> tables) {

    public record TableInfo(String schema, String name, String type, List<ColumnInfo> columns) {
    }

    public record ColumnInfo(String name, String type, int size, boolean nullable) {
    }
}
