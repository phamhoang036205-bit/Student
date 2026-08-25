package qltt.repo;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.function.Predicate;

import qltt.model.CoMa;

/**
 * Cài đặt {@link Repository} bằng {@code LinkedHashMap} trong bộ nhớ.
 * Dùng LinkedHashMap để thứ tự in ra luôn đúng thứ tự thêm vào.
 */
public class InMemoryRepository<T extends CoMa> implements Repository<T> {

    private final Map<String, T> duLieu = new LinkedHashMap<>();
    private final String tenKho;

    public InMemoryRepository(String tenKho) {
        this.tenKho = tenKho;
    }

    public String getTenKho() {
        return tenKho;
    }

    @Override
    public boolean them(T doiTuong) {
        if (doiTuong == null || doiTuong.getMa() == null || duLieu.containsKey(doiTuong.getMa())) {
            return false;
        }
        duLieu.put(doiTuong.getMa(), doiTuong);
        return true;
    }

    @Override
    public boolean xoa(String ma) {
        return duLieu.remove(ma) != null;
    }

    @Override
    public Optional<T> tim(String ma) {
        return Optional.ofNullable(duLieu.get(ma));
    }

    @Override
    public boolean tonTai(String ma) {
        return duLieu.containsKey(ma);
    }

    @Override
    public List<T> tatCa() {
        return new ArrayList<>(duLieu.values());
    }

    @Override
    public List<T> loc(Predicate<T> dieuKien) {
        List<T> ketQua = new ArrayList<>();
        for (T x : duLieu.values()) {
            if (dieuKien.test(x)) {
                ketQua.add(x);
            }
        }
        return ketQua;
    }

    @Override
    public int soLuong() {
        return duLieu.size();
    }

    @Override
    public void xoaTatCa() {
        duLieu.clear();
    }

    @Override
    public String toString() {
        return String.format("%s (%d bản ghi)", tenKho, duLieu.size());
    }
}
