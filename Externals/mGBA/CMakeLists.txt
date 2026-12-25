dolphin_fetchcontent_declare(
  mgba
  GIT_REPOSITORY https://github.com/mgba-emu/mgba.git
  GIT_SHALLOW TRUE
  GIT_TAG d93e4449b8b2ed334e70bd1eb629d3a4484851cb # 0.11.0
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
