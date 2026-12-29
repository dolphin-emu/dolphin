dolphin_fetchcontent_declare(
  xxhash
  GIT_REPOSITORY https://github.com/Cyan4973/xxHash.git
  GIT_TAG c87183a77d67f7d37e3d2d1b7eaac5e7c695e4f0 # v0.8.4
  GIT_SHALLOW TRUE
)
FetchContent_MakeAvailable(xxhash)

add_library(xxhash STATIC ${xxhash_SOURCE_DIR}/xxhash.c)
target_include_directories(xxhash INTERFACE ${xxhash_SOURCE_DIR})
add_library(xxhash::xxhash ALIAS xxhash)
