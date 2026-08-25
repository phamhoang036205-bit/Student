package qltt.model;

public enum GioiTinh {
    NAM("Nam"),
    NU("Nữ"),
    KHAC("Khác");

    private final String nhan;

    GioiTinh(String nhan) {
        this.nhan = nhan;
    }

    public String getNhan() {
        return nhan;
    }

    @Override
    public String toString() {
        return nhan;
    }
}
