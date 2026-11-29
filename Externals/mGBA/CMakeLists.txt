dolphin_fetchcontent_declare(
  mgba
  GIT_REPOSITORY https://github.com/mgba-emu/mgba.git
  # Note: GIT_SHALLOW would fail because this isn't a tag.
  GIT_TAG 55a55b1ce596921c260d8a1a28376309a0480ef8
)

set(LIBMGBA_ONLY ON)
set(USE_LZMA ON)

FetchContent_MakeAvailable(mgba)

# Use `crc32` function from zlib rather than a handrolled one.
target_compile_definitions(mgba PRIVATE HAVE_CRC32)
target_link_libraries(mgba ZLIB::ZLIB)

# We use these API features to load BIOS, ROM and save files.
target_compile_definitions(mgba INTERFACE ENABLE_VFS ENABLE_DIRECTORIES)

if(ANDROID)
  # We use VFileFromFD API with OpenAndroidContent.
  target_compile_definitions(mgba INTERFACE ENABLE_VFS_FD)
  # Missing function.
  target_compile_definitions(mgba PRIVATE -Dfutimes=futimens)
endif()

add_library(mGBA::mgba ALIAS mgba)
