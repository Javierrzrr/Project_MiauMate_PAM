-- =====================================================================
-- MiauMate — Migration 002: Role-Based Access Control (admin / member)
--
-- URUTAN: jalankan supabase/schema.sql terlebih dahulu, lalu file ini.
-- Aman dijalankan ulang (idempotent). Tidak menghapus tabel maupun data.
--
-- Prinsip keamanan:
-- - Sumber role HANYA kolom public.profiles.role (bukan user_metadata).
-- - User baru selalu 'member' (dipaksa oleh trigger, metadata diabaikan).
-- - Kolom role tidak bisa diubah lewat API (grant kolom + trigger penjaga);
--   role admin hanya bisa diberikan dari SQL Editor.
-- - Semua hak akses ditegakkan oleh RLS, bukan oleh UI.
-- =====================================================================

begin;

-- ---------------------------------------------------------------------
-- 1. Tabel profiles
-- ---------------------------------------------------------------------
create table if not exists public.profiles (
    id         uuid primary key references auth.users (id) on delete cascade,
    full_name  text,
    role       text not null default 'member',
    created_at timestamptz not null default now(),
    constraint profiles_role_check check (role in ('admin', 'member'))
);

-- ---------------------------------------------------------------------
-- 2. Trigger: buat profile otomatis setelah register (role selalu member)
-- ---------------------------------------------------------------------
create or replace function public.handle_new_user()
returns trigger
language plpgsql
security definer
set search_path = ''
as $$
begin
    insert into public.profiles (id, full_name, role)
    values (
        new.id,
        -- full_name boleh dari metadata pendaftaran; role TIDAK pernah dibaca dari metadata.
        nullif(trim(new.raw_user_meta_data ->> 'full_name'), ''),
        'member'
    )
    on conflict (id) do nothing;
    return new;
end;
$$;

drop trigger if exists on_auth_user_created on auth.users;
create trigger on_auth_user_created
    after insert on auth.users
    for each row execute function public.handle_new_user();

-- Buat profile untuk user yang sudah terdaftar sebelum migration ini (sebagai member).
insert into public.profiles (id, full_name, role)
select u.id, nullif(trim(u.raw_user_meta_data ->> 'full_name'), ''), 'member'
from auth.users u
on conflict (id) do nothing;

-- ---------------------------------------------------------------------
-- 3. Fungsi is_admin() untuk RLS
--    SECURITY DEFINER agar membaca profiles tanpa terkena RLS profiles
--    (mencegah rekursi policy). search_path dikosongkan agar aman.
-- ---------------------------------------------------------------------
create or replace function public.is_admin()
returns boolean
language sql
stable
security definer
set search_path = ''
as $$
    select exists (
        select 1
        from public.profiles p
        where p.id = (select auth.uid())
          and p.role = 'admin'
    );
$$;

revoke all on function public.is_admin() from public, anon;
grant execute on function public.is_admin() to authenticated;

-- ---------------------------------------------------------------------
-- 4. Penjaga role: user tidak bisa mengubah role (termasuk role miliknya)
--    lewat API. Di SQL Editor (tanpa JWT) perubahan role tetap diizinkan.
-- ---------------------------------------------------------------------
create or replace function public.prevent_role_change()
returns trigger
language plpgsql
set search_path = ''
as $$
begin
    if new.role is distinct from old.role
       and coalesce(auth.role(), '') in ('anon', 'authenticated') then
        raise exception 'Role tidak dapat diubah dari aplikasi'
            using errcode = '42501';
    end if;
    if new.id is distinct from old.id then
        raise exception 'ID profile tidak dapat diubah' using errcode = '42501';
    end if;
    return new;
end;
$$;

drop trigger if exists profiles_prevent_role_change on public.profiles;
create trigger profiles_prevent_role_change
    before update on public.profiles
    for each row execute function public.prevent_role_change();

-- Hak akses tabel profiles: hanya baca + ubah full_name. Insert dilakukan trigger,
-- delete mengikuti penghapusan akun di auth.users (on delete cascade).
revoke all on public.profiles from anon, authenticated;
grant select on public.profiles to authenticated;
grant update (full_name) on public.profiles to authenticated;

-- ---------------------------------------------------------------------
-- 5. RLS profiles
-- ---------------------------------------------------------------------
alter table public.profiles enable row level security;

drop policy if exists "profiles_select_own_or_admin" on public.profiles;
create policy "profiles_select_own_or_admin" on public.profiles
    for select to authenticated
    using (id = (select auth.uid()) or (select public.is_admin()));

drop policy if exists "profiles_update_own_or_admin" on public.profiles;
create policy "profiles_update_own_or_admin" on public.profiles
    for update to authenticated
    using (id = (select auth.uid()) or (select public.is_admin()))
    with check (id = (select auth.uid()) or (select public.is_admin()));

-- ---------------------------------------------------------------------
-- 6. RLS pets (menggantikan policy dari schema.sql)
--    Semua user login melihat katalog; semua boleh menambah hewan miliknya;
--    edit/hapus: pemilik atau admin.
-- ---------------------------------------------------------------------
drop policy if exists "pets_select_authenticated" on public.pets;
drop policy if exists "pets_insert_own" on public.pets;
drop policy if exists "pets_update_own" on public.pets;
drop policy if exists "pets_delete_own" on public.pets;
drop policy if exists "pets_select_all" on public.pets;
drop policy if exists "pets_update_owner_or_admin" on public.pets;
drop policy if exists "pets_delete_owner_or_admin" on public.pets;

create policy "pets_select_all" on public.pets
    for select to authenticated using (true);

create policy "pets_insert_own" on public.pets
    for insert to authenticated
    with check (owner_id = (select auth.uid()));

create policy "pets_update_owner_or_admin" on public.pets
    for update to authenticated
    using (owner_id = (select auth.uid()) or (select public.is_admin()))
    -- Member tidak bisa memindahkan kepemilikan ke user lain.
    with check (owner_id = (select auth.uid()) or (select public.is_admin()));

create policy "pets_delete_owner_or_admin" on public.pets
    for delete to authenticated
    using (owner_id = (select auth.uid()) or (select public.is_admin()));

-- ---------------------------------------------------------------------
-- 7. RLS adoption_requests (menggantikan policy dari schema.sql)
--    Member: buat & lihat pengajuan miliknya, batalkan selama Menunggu.
--    Admin: lihat semua, terima/tolak (update status), hapus.
-- ---------------------------------------------------------------------
-- Nilai status yang sah (NOT VALID: data lama tidak diperiksa ulang).
do $$
begin
    if not exists (select 1 from pg_constraint
                   where conname = 'adoption_requests_status_check'
                     and conrelid = 'public.adoption_requests'::regclass) then
        alter table public.adoption_requests
            add constraint adoption_requests_status_check
            check (status in ('Menunggu', 'Disetujui', 'Ditolak')) not valid;
    end if;
end $$;

drop policy if exists "requests_select_applicant_or_owner" on public.adoption_requests;
drop policy if exists "requests_insert_own" on public.adoption_requests;
drop policy if exists "requests_update_pet_owner" on public.adoption_requests;
drop policy if exists "requests_delete_applicant" on public.adoption_requests;
drop policy if exists "requests_select_own_or_admin" on public.adoption_requests;
drop policy if exists "requests_update_admin" on public.adoption_requests;
drop policy if exists "requests_delete_own_pending_or_admin" on public.adoption_requests;

create policy "requests_select_own_or_admin" on public.adoption_requests
    for select to authenticated
    using (applicant_id = (select auth.uid()) or (select public.is_admin()));

create policy "requests_insert_own" on public.adoption_requests
    for insert to authenticated
    with check (
        applicant_id = (select auth.uid())
        and status = 'Menunggu'
        -- hanya untuk hewan yang tersedia dan bukan milik sendiri
        and exists (
            select 1 from public.pets p
            where p.id = pet_id
              and p.status = 'Tersedia'
              and p.owner_id <> (select auth.uid())
        )
    );

create policy "requests_update_admin" on public.adoption_requests
    for update to authenticated
    using ((select public.is_admin()))
    with check ((select public.is_admin()));

create policy "requests_delete_own_pending_or_admin" on public.adoption_requests
    for delete to authenticated
    using (
        (applicant_id = (select auth.uid()) and status = 'Menunggu')
        or (select public.is_admin())
    );

-- ---------------------------------------------------------------------
-- 8. RLS care_articles (menggantikan policy dari schema.sql)
--    Semua user login membaca; hanya admin yang menulis.
-- ---------------------------------------------------------------------
drop policy if exists "articles_select_authenticated" on public.care_articles;
drop policy if exists "articles_insert_own" on public.care_articles;
drop policy if exists "articles_update_own" on public.care_articles;
drop policy if exists "articles_delete_own" on public.care_articles;
drop policy if exists "articles_select_all" on public.care_articles;
drop policy if exists "articles_insert_admin" on public.care_articles;
drop policy if exists "articles_update_admin" on public.care_articles;
drop policy if exists "articles_delete_admin" on public.care_articles;

create policy "articles_select_all" on public.care_articles
    for select to authenticated using (true);

create policy "articles_insert_admin" on public.care_articles
    for insert to authenticated
    with check ((select public.is_admin()) and author_id = (select auth.uid()));

create policy "articles_update_admin" on public.care_articles
    for update to authenticated
    using ((select public.is_admin()))
    with check ((select public.is_admin()));

create policy "articles_delete_admin" on public.care_articles
    for delete to authenticated
    using ((select public.is_admin()));

-- ---------------------------------------------------------------------
-- 9. Storage (menggantikan policy dari schema.sql)
--    pet-photos : semua user login upload ke folder <uid>/ miliknya;
--                 hapus/ubah oleh pemilik folder atau admin.
--    care-images: hanya admin.
-- ---------------------------------------------------------------------
drop policy if exists "miaumate_upload_own_folder" on storage.objects;
drop policy if exists "miaumate_update_own_folder" on storage.objects;
drop policy if exists "miaumate_delete_own_folder" on storage.objects;
drop policy if exists "pet_photos_insert_own_folder" on storage.objects;
drop policy if exists "pet_photos_update_owner_or_admin" on storage.objects;
drop policy if exists "pet_photos_delete_owner_or_admin" on storage.objects;
drop policy if exists "care_images_insert_admin" on storage.objects;
drop policy if exists "care_images_update_admin" on storage.objects;
drop policy if exists "care_images_delete_admin" on storage.objects;

create policy "pet_photos_insert_own_folder" on storage.objects
    for insert to authenticated
    with check (
        bucket_id = 'pet-photos'
        and (storage.foldername(name))[1] = (select auth.uid())::text
    );

create policy "pet_photos_update_owner_or_admin" on storage.objects
    for update to authenticated
    using (
        bucket_id = 'pet-photos'
        and ((storage.foldername(name))[1] = (select auth.uid())::text or (select public.is_admin()))
    );

create policy "pet_photos_delete_owner_or_admin" on storage.objects
    for delete to authenticated
    using (
        bucket_id = 'pet-photos'
        and ((storage.foldername(name))[1] = (select auth.uid())::text or (select public.is_admin()))
    );

create policy "care_images_insert_admin" on storage.objects
    for insert to authenticated
    with check (
        bucket_id = 'care-images'
        and (select public.is_admin())
        and (storage.foldername(name))[1] = (select auth.uid())::text
    );

create policy "care_images_update_admin" on storage.objects
    for update to authenticated
    using (bucket_id = 'care-images' and (select public.is_admin()));

create policy "care_images_delete_admin" on storage.objects
    for delete to authenticated
    using (bucket_id = 'care-images' and (select public.is_admin()));

commit;

-- =====================================================================
-- MEMBERI ROLE ADMIN (jalankan manual di SQL Editor, ganti emailnya):
--
--   update public.profiles
--   set role = 'admin'
--   where id = (select id from auth.users where email = 'admin@contoh.com');
--
-- Mengembalikan ke member:
--   update public.profiles set role = 'member'
--   where id = (select id from auth.users where email = 'admin@contoh.com');
-- =====================================================================
