dolphin_fetchcontent_declare(
  watcher
  GIT_REPOSITORY https://github.com/e-dant/watcher.git
  GIT_TAG 06f84a1314be18f5e697ebbf28c0fab2d17c9c39 # 0.14.5
  GIT_SHALLOW TRUE
  # We use watcher as a header-only library. Avoid unnecessary processing of the CMakeLists.
  # See: https://gitlab.kitware.com/cmake/cmake/-/work_items/26220
  SOURCE_SUBDIR include
)
FetchContent_MakeAvailable(watcher)

add_library(watcher INTERFACE IMPORTED GLOBAL)
set_target_properties(watcher PROPERTIES
  INTERFACE_INCLUDE_DIRECTORIES ${watcher_SOURCE_DIR}/include
)
