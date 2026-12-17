package com.example.model

enum class UserRole(val dbValue: String, val displayName: String) {
    ADMIN("ADMIN", "Administrator"),
    GURU("GURU", "Guru Mata Pelajaran"),
    WALI_KELAS("WALI_KELAS", "Wali Kelas"),
    SISWA("SISWA", "Siswa");

    companion object {
        fun fromString(value: String): UserRole =
            entries.firstOrNull { it.dbValue.equals(value, ignoreCase = true) } ?: SISWA
    }
}

enum class ClusterLabel(val label: String, val description: String) {
    TINGGI(
        label = "Tinggi",
        description = "Siswa memiliki penguasaan sangat baik pada mata pelajaran umum, kejuruan, maupun asesmen akhir semester."
    ),
    SEDANG(
        label = "Sedang",
        description = "Siswa menunjukkan pencapaian stabil dan memadai, namun masih memiliki ruang peningkatan pada aspek tertentu."
    ),
    RENDAH(
        label = "Rendah",
        description = "Siswa memerlukan pendampingan belajar terstruktur, remedial, dan evaluasi berkala bersama wali kelas serta guru."
    );

    companion object {
        fun fromString(value: String): ClusterLabel =
            entries.firstOrNull { it.label.equals(value, ignoreCase = true) } ?: SEDANG
    }
}

enum class KelompokMapel(val dbValue: String, val displayName: String) {
    UMUM("umum", "Mata Pelajaran Umum"),
    KEJURUAN("kejuruan", "Mata Pelajaran Kejuruan");

    companion object {
        fun fromString(value: String): KelompokMapel =
            entries.firstOrNull { it.dbValue.equals(value, ignoreCase = true) } ?: UMUM
    }
}
