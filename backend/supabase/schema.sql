-- =====================================================================
-- SKEMA DATABASE SUPABASE (PostgreSQL)
-- Aplikasi Daftar Tugas Kuliah  -> 3 tabel: mata_kuliah, tugas, catatan
--
-- Cara pakai: buka Supabase Dashboard -> SQL Editor -> New query,
-- paste seluruh isi file ini, lalu klik RUN.
-- =====================================================================

-- ---------------------------------------------------------------------
-- TABEL 1: mata_kuliah  (tabel induk)
-- ---------------------------------------------------------------------
create table if not exists public.mata_kuliah (
  id          bigint generated always as identity primary key, -- id otomatis naik (1,2,3,...)
  nama        text        not null,                            -- nama mata kuliah
  dosen       text        not null,                            -- nama dosen pengampu
  created_at  timestamptz not null default now()               -- waktu data dibuat
);

-- ---------------------------------------------------------------------
-- TABEL 2: tugas  (anak dari mata_kuliah)
-- on delete cascade = kalau mata kuliah dihapus, tugasnya ikut terhapus
-- ---------------------------------------------------------------------
create table if not exists public.tugas (
  id              bigint generated always as identity primary key,
  nama            text        not null,                                       -- nama tugas
  mata_kuliah_id  bigint      not null references public.mata_kuliah(id)
                              on delete cascade,                              -- FOREIGN KEY
  selesai         boolean     not null default false,                         -- status selesai / belum
  created_at      timestamptz not null default now()
);

-- ---------------------------------------------------------------------
-- TABEL 3: catatan  (anak dari tugas)
-- ---------------------------------------------------------------------
create table if not exists public.catatan (
  id          bigint generated always as identity primary key,
  tugas_id    bigint      not null references public.tugas(id)
                          on delete cascade,                                  -- FOREIGN KEY
  isi         text        not null,                                           -- isi catatan
  created_at  timestamptz not null default now()
);

-- Index supaya pencarian berdasarkan foreign key lebih cepat
create index if not exists idx_tugas_mata_kuliah on public.tugas(mata_kuliah_id);
create index if not exists idx_catatan_tugas     on public.catatan(tugas_id);

-- ---------------------------------------------------------------------
-- KEAMANAN: aktifkan Row Level Security (RLS) di semua tabel.
-- Tanpa policy, publishable key (anon) TIDAK bisa baca/tulis sama sekali.
-- Data hanya bisa diakses lewat backend (Vercel) yang memakai secret key,
-- karena secret key otomatis melewati RLS.
-- ---------------------------------------------------------------------
alter table public.mata_kuliah enable row level security;
alter table public.tugas       enable row level security;
alter table public.catatan     enable row level security;
