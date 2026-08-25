package qltt.model;

/**
 * Mọi thực thể trong hệ thống đều có một mã định danh (khóa chính).
 * Nhờ interface này mà Repository&lt;T&gt; có thể tra cứu theo mã một cách tổng quát.
 */
public interface CoMa {
    String getMa();
}
