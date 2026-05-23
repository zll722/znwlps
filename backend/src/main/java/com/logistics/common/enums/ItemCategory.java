package com.logistics.common.enums;

/**
 * 物品类型枚举：定义物品类型到仓库类型、车辆类型的映射关系
 * warehouseType: 0=普通仓 1=冷藏仓 2=大件仓 3=医药仓
 * vehicleType: 对应 t_vehicle.type 字段值
 */
public enum ItemCategory {

    DOCUMENT("文件资料",   0, "普通快递车"),
    ELECTRONICS("电子产品", 0, "普通快递车"),
    CLOTHING("服装鞋帽",   0, "普通快递车"),
    FRESH("生鲜食品",      1, "冷链车"),
    FROZEN("冷冻食品",     1, "冷链车"),
    LARGE("大件货物",      2, "货车"),
    FURNITURE("家具家电",  2, "货车"),
    MEDICAL("医疗药品",    3, "医药冷链车"),
    VALUABLE("贵重物品",   0, "专业安保车"),
    OTHER("其他",          0, "普通快递车");

    private final String label;
    /** 对应仓库类型，用于路由最近仓库 */
    private final int warehouseType;
    /** 对应车辆类型字符串，用于派单时筛选配送员 */
    private final String vehicleType;

    ItemCategory(String label, int warehouseType, String vehicleType) {
        this.label = label;
        this.warehouseType = warehouseType;
        this.vehicleType = vehicleType;
    }

    public String getLabel() { return label; }
    public int getWarehouseType() { return warehouseType; }
    public String getVehicleType() { return vehicleType; }

    /**
     * 根据物品类型标签查找枚举，匹配不到时返回 OTHER
     */
    public static ItemCategory fromLabel(String label) {
        if (label == null) return OTHER;
        for (ItemCategory c : values()) {
            if (c.label.equals(label)) return c;
        }
        return OTHER;
    }

    /**
     * 根据物品类型标签获取所需仓库类型
     */
    public static int getWarehouseType(String itemTypeLabel) {
        return fromLabel(itemTypeLabel).warehouseType;
    }

    /**
     * 根据物品类型标签获取所需车辆类型
     */
    public static String getVehicleType(String itemTypeLabel) {
        return fromLabel(itemTypeLabel).vehicleType;
    }

    /**
     * 根据车辆类型获取所有匹配的物品类型标签列表
     */
    public static java.util.List<String> getItemTypesByVehicleType(String vehicleType) {
        if (vehicleType == null) return java.util.Collections.emptyList();
        java.util.List<String> result = new java.util.ArrayList<>();
        for (ItemCategory c : values()) {
            if (c.vehicleType.equals(vehicleType)) {
                result.add(c.label);
            }
        }
        return result;
    }
}
