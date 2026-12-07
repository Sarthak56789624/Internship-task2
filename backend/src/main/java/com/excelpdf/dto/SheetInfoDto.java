package com.excelpdf.dto;

public record SheetInfoDto(
        int index,
        String name,
        int rowCount,
        int columnCount,
        boolean empty,
        boolean hidden,
        boolean hasMergedCells,
        boolean hasCharts
) {
}
