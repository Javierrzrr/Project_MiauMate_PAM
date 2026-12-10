# CLAUDE.md — Aturan Pengembangan MiauMate

MiauMate adalah aplikasi Android untuk **adopsi hewan** dan **edukasi perawatan hewan peliharaan**.
Dokumen ini adalah aturan utama pengembangan. Semua kode baru WAJIB mengikuti aturan di bawah.

- Package: `com.example.miaumate`
- Modul: `:app` (single module)

---

## 1. Tech Stack (wajib)

| Area | Teknologi |
|---|---|
| Bahasa | Kotlin |
| UI | Jetpack Compose + Material 3 |
| Arsitektur | MVVM + Repository Pattern |
| State | `StateFlow` (UI state) di `ViewModel` |
| Async | Kotlin Coroutines (`viewModelScope`, `Dispatchers.IO` di data layer) |
| Navigasi | Navigation Compose (rute type-safe dengan `@Serializable`) |
| Backend | Supabase (PostgreSQL via Postgrest, Auth, Storage) — `supabase-kt` |
| Gambar | Coil 3 (`coil-compose` + `coil-network-ktor3`, memakai Ktor yang sama dengan Supabase) |
| DI | `SupabaseProvider` (object singleton) + ViewModel Factory; tanpa Hilt/KSP kecuali disepakati |

### Konfigurasi build yang sudah ada (jangan diubah tanpa alasan)
- Gradle 9.5.0, AGP 9.3.3, Kotlin 2.4.21, Compose BOM 2026.02.01.
- supabase-kt 3.9.0 (BOM), Ktor 3.6.0 (`ktor-client-android`), kotlinx-serialization 1.11.0, Navigation Compose 2.10.2, Coil 3.4.0.
- Coil sengaja di 3.4.0: versi 3.5+ menaikkan Compose melewati BOM dan 3.7 butuh compileSdk 37.1.
- `compileSdk`/`targetSdk` 37, `minSdk` 24, Java 11, **core library desugaring aktif** (diperlukan supabase-kt untuk minSdk < 26).
- JDK untuk build dari terminal: JBR bawaan Android Studio (`C:\Program Files\Android\Android Studio\jbr`).
- AGP 9 memiliki **Kotlin bawaan** → JANGAN menambahkan plugin `org.jetbrains.kotlin.android`.
- Semua versi dependency dikelola di `gradle/libs.versions.toml` (Version Catalog). Jangan menulis versi langsung di `build.gradle.kts`.
- Plugin `kotlin.plugin.serialization` harus memakai versi yang sama dengan Kotlin (`version.ref = "kotlin"`).

---

## 2. Aturan Utama

1. **Kotlin only.** Tidak boleh ada file Java.
2. **Jetpack Compose only.** Tidak boleh ada XML layout (`res/layout`), Fragment, atau View-based UI.
   XML hanya boleh untuk file yang diwajibkan platform: `AndroidManifest.xml`, `res/values/*` (strings, themes, colors), launcher icon, dan `res/xml/*` (backup rules).
3. **Material 3.** Gunakan komponen `androidx.compose.material3`. Warna, tipografi, dan shape diambil dari `MaterialTheme` (`core/theme`), bukan hardcode.
4. **MVVM Architecture.** Alur data satu arah: `Screen` → `ViewModel` → `Repository` → Supabase.
5. **ViewModel pada setiap fitur.** Setiap layar/fitur memiliki ViewModel sendiri.
6. **Repository Pattern.** ViewModel hanya bergantung pada **interface** repository. Interface dan implementasi ada di `XxxRepository.kt` fitur (atau `data/repository` bila dipakai bersama).
7. **StateFlow untuk UI State.** ViewModel mengekspos `StateFlow<XxxUiState>` (read-only); `MutableStateFlow` bersifat `private`. Di Compose, kumpulkan dengan `collectAsStateWithLifecycle()`.
8. **Supabase sebagai backend.** Auth → Supabase Auth, data → Supabase PostgreSQL (Postgrest), file → Supabase Storage.
9. **Semua data berasal dari database.** Daftar hewan, artikel, profil, favorit, dan pengajuan adopsi diambil dari Supabase.
10. **LazyColumn untuk menampilkan data** berbentuk daftar (atau `LazyVerticalGrid`/`LazyRow` bila desain menuntut). Selalu berikan `key` unik (mis. `id`) pada `items`.
11. **Supabase Storage untuk upload foto.** Foto dipilih dengan Photo Picker, diunggah ke bucket Storage, lalu URL/path-nya disimpan ke tabel database.
12. **Loading, success, empty, dan error state** wajib ditangani di setiap layar yang memuat data. Error state menyediakan tombol **Coba lagi**.
13. **Jangan gunakan dummy data sebagai pengganti database.** Data contoh hanya boleh di `@Preview` atau di fake repository untuk **test**, tidak pernah di kode produksi.
14. **Jangan menaruh `service_role` key di Android.** Aplikasi hanya memakai **anon/publishable key**. Keamanan data dijamin oleh **Row Level Security (RLS)** di Supabase.
15. **Jangan menulis business logic di Composable.** Composable hanya menampilkan state dan meneruskan event ke ViewModel. Validasi, pemanggilan repository, dan transformasi data ada di ViewModel/Repository.
16. **Jangan mengubah file yang sudah berfungsi tanpa alasan yang jelas.** Setiap perubahan pada file yang sudah bekerja harus punya alasan yang disebutkan (bug, kebutuhan fitur, atau refactor yang disepakati).

---

## 3. Struktur Package

```
com.example.miaumate/
├── MiauMateApp.kt                  // Application: AppContainer + ImageLoader Coil global
├── AppContainer.kt                 // Manual DI: satu instance setiap repository
├── MainActivity.kt                 // setContent { MiauMateTheme { AppNavGraph(authViewModel) } }
├── core/
│   ├── navigation/                 // Routes (@Serializable), AppNavGraph, BottomNavigationBar
│   ├── supabase/                   // SupabaseProvider (singleton client), SupabaseTables, SupabaseBuckets
│   ├── theme/                      // Color, Type, Theme (cream, orange pastel, sage green)
│   ├── components/                 // UiState, Loading/Empty/ErrorContent, form, ilustrasi, PetImage, ...
│   └── util/                       // Validators, ErrorMapper (pesan error Indonesia), Formatters
├── data/
│   └── repository/                 // repository bersama lintas fitur: StorageRepository (upload foto)
└── feature/
    ├── auth/                       // Login, Register, AuthViewModel, AuthRepository, AuthUiState
    ├── home/                       // HomeScreen, HomeViewModel, HomeUiState
    ├── pets/                       // PetsScreen, PetDetailScreen, AddPetScreen, PetsViewModel, PetsRepository, PetModel, PetsUiState
    ├── adoption/                   // AdoptionRequestScreen, MyRequestsScreen, AdoptionViewModel, AdoptionRepository, ...
    ├── care/                       // CareArticlesScreen, CareArticleDetailScreen, AddCareArticleScreen, ...
    ├── profile/                    // ProfileScreen, ProfileViewModel, ProfileUiState, ProfileRepository, ProfileModel (role)
    └── admin/                      // AdminDashboardScreen, AdminRequestsScreen, AdminUsersScreen + ViewModel-nya
```

Catatan:
- Repository dan model milik satu fitur berada di folder fitur itu (`XxxRepository.kt` berisi
  interface + `XxxRepositoryImpl`, `XxxModel.kt` berisi `@Serializable` data class tabel).
- Repository yang dipakai beberapa fitur ada di `data/repository`.
- ViewModel hanya bergantung pada interface repository; instance dibuat di `AppContainer`.
- Skema database, RLS, dan bucket Storage ada di `supabase/schema.sql`.

---

## 4. Struktur Setiap Fitur (konsisten)

Setiap fitur di `feature/<fitur>/` berisi:

```
<fitur>/
├── XxxScreen.kt       // Composable stateful (ambil ViewModel) + stateless XxxContent + @Preview
├── XxxViewModel.kt    // logic + StateFlow<XxxUiState> + Factory
├── XxxUiState.kt      // data class / sealed interface state layar
├── XxxRepository.kt   // interface + implementasi Supabase (bila fitur mengakses data)
└── XxxModel.kt        // @Serializable model tabel (bila fitur punya tabel)
```

### 4.1 UI State
Gunakan state umum dari `core/components/UiState.kt` untuk data yang dimuat:

```kotlin
sealed interface UiState<out T> {
    data object Loading : UiState<Nothing>
    data class Success<T>(val data: T) : UiState<T>
    data object Empty : UiState<Nothing>
    data class Error(val message: String) : UiState<Nothing>
}
```

Untuk layar form (login, tambah hewan), gunakan `data class XxxUiState(...)` berisi field input, `isLoading`, `errorMessage`, dan flag hasil (mis. `isSuccess`).

### 4.2 ViewModel
```kotlin
class PetListViewModel(
    private val petRepository: PetRepository
) : ViewModel() {

    private val _uiState = MutableStateFlow<UiState<List<Pet>>>(UiState.Loading)
    val uiState: StateFlow<UiState<List<Pet>>> = _uiState.asStateFlow()

    init { loadPets() }

    fun loadPets() {
        viewModelScope.launch {
            _uiState.value = UiState.Loading
            petRepository.getPets()
                .onSuccess { pets ->
                    _uiState.value = if (pets.isEmpty()) UiState.Empty else UiState.Success(pets)
                }
                .onFailure { e ->
                    _uiState.value = UiState.Error(e.message ?: "Terjadi kesalahan")
                }
        }
    }

    companion object {
        val Factory: ViewModelProvider.Factory = viewModelFactory {
            initializer {
                PetListViewModel(miauMateApp().container.petsRepository)
            }
        }
    }
}
```

Aturan ViewModel:
- Tidak boleh menyimpan referensi `Context`, `Activity`, atau Composable.
- Tidak memanggil Supabase langsung — selalu lewat repository.
- Argumen navigasi diambil lewat `SavedStateHandle` (`savedStateHandle.toRoute<...>()`).

### 4.3 Screen
```kotlin
@Composable
fun PetListScreen(
    onPetClick: (String) -> Unit,
    viewModel: PetListViewModel = viewModel(factory = PetListViewModel.Factory)
) {
    val uiState by viewModel.uiState.collectAsStateWithLifecycle()
    PetListContent(uiState = uiState, onPetClick = onPetClick, onRetry = viewModel::loadPets)
}

@Composable
private fun PetListContent(
    uiState: UiState<List<Pet>>,
    onPetClick: (String) -> Unit,
    onRetry: () -> Unit
) {
    when (uiState) {
        UiState.Loading -> LoadingContent()
        UiState.Empty -> EmptyContent(message = "Belum ada hewan untuk diadopsi")
        is UiState.Error -> ErrorContent(message = uiState.message, onRetry = onRetry)
        is UiState.Success -> LazyColumn {
            items(uiState.data, key = { it.id }) { pet ->
                PetCard(pet = pet, onClick = { onPetClick(pet.id) })
            }
        }
    }
}
```

Aturan Screen:
- Pisahkan **stateful** (`XxxScreen`, memegang ViewModel) dan **stateless** (`XxxContent`, menerima state + lambda) agar mudah di-preview dan di-test.
- Navigasi dikirim sebagai lambda (`onPetClick`, `onBack`), bukan `NavController` di dalam Screen.
- Gambar dimuat dengan `AsyncImage` (Coil) beserta placeholder/error.

### 4.4 Repository
```kotlin
// feature/pets/PetsRepository.kt
interface PetRepository {
    suspend fun getPets(): Result<List<Pet>>
    suspend fun getPetById(id: String): Result<Pet>
}

// feature/pets/PetsRepository.kt (lanjutan)
class PetRepositoryImpl(private val supabase: SupabaseClient) : PetRepository {
    override suspend fun getPets(): Result<List<Pet>> = withContext(Dispatchers.IO) {
        runCatching {
            supabase.from("pets").select().decodeList<PetDto>().map { it.toDomain() }
        }
    }
    // ...
}
```

Aturan Repository:
- Mengembalikan `Result<T>` (atau `Flow<T>` untuk data realtime); exception Supabase tidak boleh bocor ke UI.
- Model (`@Serializable`) ada di `XxxModel.kt` fitur; mapping/transformasi dilakukan di repository, bukan di UI.
- Nama tabel & bucket dijadikan konstanta (mis. `SupabaseTables.PETS`, `SupabaseBuckets.PET_PHOTOS`).

---

## 5. Supabase & Keamanan

- `SUPABASE_URL` dan `SUPABASE_PUBLISHABLE_KEY` disimpan di `local.properties` (tidak di-commit), dibaca ke `BuildConfig`.
- **DILARANG** menaruh `service_role` key, password database, atau secret lain di kode/aset Android.
- Setiap tabel wajib mengaktifkan **RLS** dengan policy yang sesuai (mis. user hanya boleh mengubah data miliknya).
- Upload foto: path file `<user_id>/<uuid>.jpg` di bucket Storage; simpan path/URL publik ke tabel.
- Skema SQL (tabel, policy, bucket) didokumentasikan di folder `supabase/` pada root project.
  Urutan menjalankan: `schema.sql` lalu `rbac.sql`.

### 5.1 Role (RBAC: `admin` / `member`)
- Sumber role satu-satunya adalah kolom `profiles.role`. **Jangan** membaca role dari `user_metadata`.
- User baru selalu `member` (trigger `handle_new_user`). Halaman register **tidak boleh** punya pilihan role.
- Role `admin` hanya diberikan manual lewat SQL Editor; role tidak bisa diubah dari aplikasi (grant kolom + trigger).
- Hak akses ditegakkan **RLS** (`public.is_admin()`); menyembunyikan tombol di UI hanya pelengkap.
- Update/delete yang ditolak RLS mengembalikan 0 baris, bukan error: repository meminta `select()` dan
  melempar `AccessDeniedException` bila hasilnya kosong.

---

## 6. Navigasi

- Rute didefinisikan sebagai `@Serializable object/data class` di `core/navigation/Routes.kt`.
- `AppNavGraph` memilih tujuan dari `AuthViewModel.accessState` (session + role dari `profiles`):
  Login/Register, `AdminNavGraph` (Admin Dashboard), atau `MemberDashboardScreen`
  (bottom bar Beranda, Adopsi, Pengajuan, Pet Care, Profil).
- Hanya kirim **ID** sebagai argumen navigasi; layar tujuan memuat data dari repository.

---

## 7. Konvensi Kode

- Nama file & class: `PascalCase` (`PetDetailViewModel.kt`); fungsi & variabel: `camelCase`.
- Teks yang tampil ke user ditulis dalam **Bahasa Indonesia**.
- Gunakan `Modifier` sebagai parameter opsional pertama setelah parameter wajib pada Composable.
- Setiap Composable layar memiliki `@Preview` yang memakai `XxxContent` dengan data contoh lokal (khusus preview).
- Hindari `!!`; tangani nullability secara eksplisit.

---

## 8. Testing

- Unit test ViewModel di `src/test` memakai **fake repository** (implementasi interface) dan `kotlinx-coroutines-test`.
- Uji minimal transisi state: Loading → Success / Empty / Error.

---

## 9. Alur Kerja

- Kerjakan per tahap; setiap tahap harus **build sukses** (`./gradlew assembleDebug`) sebelum lanjut.
- Tambah dependency hanya melalui `libs.versions.toml` dan pastikan kompatibel dengan Kotlin/AGP yang dipakai.
- Sebelum mengubah file yang sudah berfungsi, jelaskan alasannya.
- Jangan menghapus atau mengganti fitur yang berjalan demi refactor yang tidak diminta.
