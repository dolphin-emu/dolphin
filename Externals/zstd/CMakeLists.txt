dolphin_fetchcontent_declare(
    zstd
    GIT_REPOSITORY https://github.com/meta/zstd.git
    GIT_TAG 916e8e70b33317d469a41ee837e47317807815c8 # v1.6.0
    GIT_SHALLOW TRUE
)

set(CMAKE_POLICY_DEFAULT_CMP0077 NEW)
set(ZSTD_BUILD_PROGRAMS OFF)
set(ZSTD_BUILD_SHARED OFF)

FetchContent_MakeAvailable(zstd)

add_library(zstd::zstd ALIAS libzstd_static)
