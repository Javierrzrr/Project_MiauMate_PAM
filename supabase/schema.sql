-- =====================================================================
-- MiauMate — skema, hak akses, RLS, dan Storage
-- Jalankan seluruh file ini di Supabase Dashboard → SQL Editor.
-- Aman dijalankan ulang (idempotent).
--
-- Tabel pets, adoption_requests, dan care_articles SUDAH ADA di project;
-- "create table if not exists" hanya berjalan jika tabel belum ada.
-- =====================================================================

-- ---------------------------------------------------------------------
-- 1. Tabel
-- ---------------------------------------------------------------------
create table if not exists public.pets (
    id          uuid primary key default gen_random_uuid(),
    owner_id    uuid not null references auth.users (id) on delete cascade,
    name        text not null,
    species     text not null,              -- 'Kucing' | 'Anjing' | 'Lainnya'
    breed       text not null,
    age         integer not null,           -- umur dalam BULAN
    gender      text not null,              -- 'Jantan' | 'Betina'
    description text not null,
    location    text not null,
    image_url   text,
    status      text not null default 'Tersedia', -- 'Tersedia' | 'Dalam Proses' | 'Diadopsi'
    created_at  timestamptz not null default now()
);

create table if not exists public.adoption_requests (
    id           uuid primary key default gen_random_uuid(),
    pet_id       uuid not null references public.pets (id) on delete cascade,
    applicant_id uuid not null references auth.users (id) on delete cascade,
    reason       text not null,
    contact      text not null,
    status       text not null default 'Menunggu', -- 'Menunggu' | 'Disetujui' | 'Ditolak'
    created_at   timestamptz not null default now()
);

create table if not exists public.care_articles (
    id         uuid primary key default gen_random_uuid(),
    author_id  uuid not null references auth.users (id) on delete cascade,
    title      text not null,
    content    text not null,
    category   text not null,
    image_url  text,
    created_at timestamptz not null default now()
);

-- Default untuk tabel yang sudah ada sebelumnya
alter table public.pets              alter column id         set default gen_random_uuid();
alter table public.pets              alter column created_at set default now();
alter table public.pets              alter column status     set default 'Tersedia';
alter table public.adoption_requests alter column id         set default gen_random_uuid();
alter table public.adoption_requests alter column created_at set default now();
alter table public.adoption_requests alter column status     set default 'Menunggu';
alter table public.care_articles     alter column id         set default gen_random_uuid();
alter table public.care_articles     alter column created_at set default now();

-- Relasi adoption_requests.pet_id → pets.id (jika belum ada)
do $$
begin
    if not exists (
        select 1 from pg_constraint
        where conrelid = 'public.adoption_requests'::regclass
          and contype = 'f'
          and conkey = array[(select attnum from pg_attribute
                              where attrelid = 'public.adoption_requests'::regclass
                                and attname = 'pet_id')]
    ) then
        alter table public.adoption_requests
            add constraint adoption_requests_pet_id_fkey
            foreign key (pet_id) references public.pets (id) on delete cascade;
    end if;
end $$;

-- Satu user hanya boleh mengajukan satu kali untuk hewan yang sama.
-- (Gagal jika sudah ada data ganda; hapus duplikat terlebih dahulu.)
create unique index if not exists adoption_requests_pet_applicant_key
    on public.adoption_requests (pet_id, applicant_id);

create index if not exists pets_created_at_idx          on public.pets (created_at desc);
create index if not exists adoption_requests_applicant_idx on public.adoption_requests (applicant_id);
create index if not exists care_articles_created_at_idx on public.care_articles (created_at desc);

-- ---------------------------------------------------------------------
-- 2. Hak akses: hanya user yang login (role authenticated)
-- ---------------------------------------------------------------------
revoke all on public.pets, public.adoption_requests, public.care_articles from anon;
grant select, insert, update, delete on public.pets              to authenticated;
grant select, insert, update, delete on public.adoption_requests to authenticated;
grant select, insert, update, delete on public.care_articles     to authenticated;

-- ---------------------------------------------------------------------
-- 3. Row Level Security
-- ---------------------------------------------------------------------
alter table public.pets              enable row level security;
alter table public.adoption_requests enable row level security;
alter table public.care_articles     enable row level security;

-- pets
drop policy if exists "pets_select_authenticated" on public.pets;
create policy "pets_select_authenticated" on public.pets
    for select to authenticated using (true);

drop policy if exists "pets_insert_own" on public.pets;
create policy "pets_insert_own" on public.pets
    for insert to authenticated with check (owner_id = (select auth.uid()));

drop policy if exists "pets_update_own" on public.pets;
create policy "pets_update_own" on public.pets
    for update to authenticated
    using (owner_id = (select auth.uid()))
    with check (owner_id = (select auth.uid()));

drop policy if exists "pets_delete_own" on public.pets;
create policy "pets_delete_own" on public.pets
    for delete to authenticated using (owner_id = (select auth.uid()));

-- adoption_requests
drop policy if exists "requests_select_applicant_or_owner" on public.adoption_requests;
create policy "requests_select_applicant_or_owner" on public.adoption_requests
    for select to authenticated using (
        applicant_id = (select auth.uid())
        or exists (select 1 from public.pets p
                   where p.id = pet_id and p.owner_id = (select auth.uid()))
    );

drop policy if exists "requests_insert_own" on public.adoption_requests;
create policy "requests_insert_own" on public.adoption_requests
    for insert to authenticated with check (
        applicant_id = (select auth.uid())
        and status = 'Menunggu'
        -- tidak boleh mengadopsi hewan milik sendiri
        and not exists (select 1 from public.pets p
                        where p.id = pet_id and p.owner_id = (select auth.uid()))
    );

drop policy if exists "requests_update_pet_owner" on public.adoption_requests;
create policy "requests_update_pet_owner" on public.adoption_requests
    for update to authenticated using (
        exists (select 1 from public.pets p
                where p.id = pet_id and p.owner_id = (select auth.uid()))
    );

drop policy if exists "requests_delete_applicant" on public.adoption_requests;
create policy "requests_delete_applicant" on public.adoption_requests
    for delete to authenticated using (applicant_id = (select auth.uid()));

-- care_articles
drop policy if exists "articles_select_authenticated" on public.care_articles;
create policy "articles_select_authenticated" on public.care_articles
    for select to authenticated using (true);

drop policy if exists "articles_insert_own" on public.care_articles;
create policy "articles_insert_own" on public.care_articles
    for insert to authenticated with check (author_id = (select auth.uid()));

drop policy if exists "articles_update_own" on public.care_articles;
create policy "articles_update_own" on public.care_articles
    for update to authenticated
    using (author_id = (select auth.uid()))
    with check (author_id = (select auth.uid()));

drop policy if exists "articles_delete_own" on public.care_articles;
create policy "articles_delete_own" on public.care_articles
    for delete to authenticated using (author_id = (select auth.uid()));

-- ---------------------------------------------------------------------
-- 4. Storage: bucket publik untuk foto, upload hanya ke folder <uid>/
-- ---------------------------------------------------------------------
insert into storage.buckets (id, name, public, file_size_limit, allowed_mime_types)
values
    ('pet-photos',  'pet-photos',  true, 5242880, array['image/jpeg', 'image/png', 'image/webp']),
    ('care-images', 'care-images', true, 5242880, array['image/jpeg', 'image/png', 'image/webp'])
on conflict (id) do update
    set public = excluded.public,
        file_size_limit = excluded.file_size_limit,
        allowed_mime_types = excluded.allowed_mime_types;

drop policy if exists "miaumate_upload_own_folder" on storage.objects;
create policy "miaumate_upload_own_folder" on storage.objects
    for insert to authenticated with check (
        bucket_id in ('pet-photos', 'care-images')
        and (storage.foldername(name))[1] = (select auth.uid())::text
    );

drop policy if exists "miaumate_update_own_folder" on storage.objects;
create policy "miaumate_update_own_folder" on storage.objects
    for update to authenticated using (
        bucket_id in ('pet-photos', 'care-images')
        and (storage.foldername(name))[1] = (select auth.uid())::text
    );

drop policy if exists "miaumate_delete_own_folder" on storage.objects;
create policy "miaumate_delete_own_folder" on storage.objects
    for delete to authenticated using (
        bucket_id in ('pet-photos', 'care-images')
        and (storage.foldername(name))[1] = (select auth.uid())::text
    );
-- Bucket publik: gambar dibaca lewat public URL, tidak perlu policy SELECT.
