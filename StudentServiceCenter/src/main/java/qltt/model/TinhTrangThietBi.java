package qltt.model;

public enum TinhTrangThietBi {
    CON_DUNG("Còn sử dụng"),
    HONG("Hỏng"),
    DANG_MUON("Đã cho mượn");

    private final String nhan;

    TinhTrangThietBi(String nhan) {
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
