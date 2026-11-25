package model;

import java.util.List;

// Hasil query berhalaman beserta jumlah induk yang cocok dengan filter.
public final class HasilHalaman<T> {
    private final List<T> data;
    private final long totalData;

    public HasilHalaman(List<T> data, long totalData) {
        // Salinan immutable agar data tidak bisa diubah dari luar
        this.data = List.copyOf(data);
        this.totalData = totalData;
    }

    public List<T> getData() { return data; }
    public long getTotalData() { return totalData; }

    public int getJumlahHalaman(int ukuranHalaman) {
        if (ukuranHalaman <= 0) throw new IllegalArgumentException("Ukuran halaman tidak valid.");
        // Pembulatan ke atas, minimal 1 halaman
        return Math.max(1, (int) ((totalData + ukuranHalaman - 1) / ukuranHalaman));
    }
}