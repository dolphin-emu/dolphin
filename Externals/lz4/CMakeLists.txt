dolphin_fetchcontent_declare(
    lz4
    GIT_REPOSITORY https://github.com/lz4/lz4.git
    GIT_TAG 36f36d0f3e59668936da3d2b3a48e85cd1613062 # v1.12.0
    GIT_SHALLOW TRUE
    SOURCE_SUBDIR build/cmake
)

set(LZ4_STATIC_MULTITHREAD ON CACHE BOOL "" FORCE)

FetchContent_MakeAvailable(lz4)

add_library(LZ4::LZ4 ALIAS lz4_static)
