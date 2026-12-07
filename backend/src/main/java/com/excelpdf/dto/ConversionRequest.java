package com.excelpdf.dto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;

import java.util.List;

public class ConversionRequest {

    private List<String> selectedSheets;
    private String pageSize = "A4";
    private String orientation = "PORTRAIT";
    private String marginPreset = "NORMAL";

    @Min(0)
    @Max(5)
    private Double customTopMargin = 0.75;

    @Min(0)
    @Max(5)
    private Double customBottomMargin = 0.75;

    @Min(0)
    @Max(5)
    private Double customLeftMargin = 0.7;

    @Min(0)
    @Max(5)
    private Double customRightMargin = 0.7;

    private String scalingOption = "FIT_ALL_COLUMNS";

    @Min(10)
    @Max(400)
    private Integer customScalePercent = 100;

    private boolean showGridlines = true;
    private boolean showRowColHeadings = false;
    private boolean repeatHeaderRows = false;
    private String headerRowsRange = "1:1";
    private String pageRange = "";
    private String outputMode = "COMBINED";

    public List<String> getSelectedSheets() {
        return selectedSheets;
    }

    public void setSelectedSheets(List<String> selectedSheets) {
        this.selectedSheets = selectedSheets;
    }

    public String getPageSize() {
        return pageSize;
    }

    public void setPageSize(String pageSize) {
        this.pageSize = pageSize;
    }

    public String getOrientation() {
        return orientation;
    }

    public void setOrientation(String orientation) {
        this.orientation = orientation;
    }

    public String getMarginPreset() {
        return marginPreset;
    }

    public void setMarginPreset(String marginPreset) {
        this.marginPreset = marginPreset;
    }

    public Double getCustomTopMargin() {
        return customTopMargin;
    }

    public void setCustomTopMargin(Double customTopMargin) {
        this.customTopMargin = customTopMargin;
    }

    public Double getCustomBottomMargin() {
        return customBottomMargin;
    }

    public void setCustomBottomMargin(Double customBottomMargin) {
        this.customBottomMargin = customBottomMargin;
    }

    public Double getCustomLeftMargin() {
        return customLeftMargin;
    }

    public void setCustomLeftMargin(Double customLeftMargin) {
        this.customLeftMargin = customLeftMargin;
    }

    public Double getCustomRightMargin() {
        return customRightMargin;
    }

    public void setCustomRightMargin(Double customRightMargin) {
        this.customRightMargin = customRightMargin;
    }

    public String getScalingOption() {
        return scalingOption;
    }

    public void setScalingOption(String scalingOption) {
        this.scalingOption = scalingOption;
    }

    public Integer getCustomScalePercent() {
        return customScalePercent;
    }

    public void setCustomScalePercent(Integer customScalePercent) {
        this.customScalePercent = customScalePercent;
    }

    public boolean isShowGridlines() {
        return showGridlines;
    }

    public void setShowGridlines(boolean showGridlines) {
        this.showGridlines = showGridlines;
    }

    public boolean isShowRowColHeadings() {
        return showRowColHeadings;
    }

    public void setShowRowColHeadings(boolean showRowColHeadings) {
        this.showRowColHeadings = showRowColHeadings;
    }

    public boolean isRepeatHeaderRows() {
        return repeatHeaderRows;
    }

    public void setRepeatHeaderRows(boolean repeatHeaderRows) {
        this.repeatHeaderRows = repeatHeaderRows;
    }

    public String getHeaderRowsRange() {
        return headerRowsRange;
    }

    public void setHeaderRowsRange(String headerRowsRange) {
        this.headerRowsRange = headerRowsRange;
    }

    public String getPageRange() {
        return pageRange;
    }

    public void setPageRange(String pageRange) {
        this.pageRange = pageRange;
    }

    public String getOutputMode() {
        return outputMode;
    }

    public void setOutputMode(String outputMode) {
        this.outputMode = outputMode;
    }
}
