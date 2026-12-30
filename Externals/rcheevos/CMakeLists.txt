dolphin_fetchcontent_declare(
  rcheevos
  GIT_REPOSITORY https://github.com/RetroAchievements/rcheevos.git
  GIT_TAG 1433173220a7eaede6a9ed7a18e94117be1821e0 # v12.5.0
  GIT_SHALLOW TRUE
)
FetchContent_MakeAvailable(rcheevos)

file(GLOB rcheevos_sources
  "${rcheevos_SOURCE_DIR}/include/*.h"
  "${rcheevos_SOURCE_DIR}/src/*.c"
  "${rcheevos_SOURCE_DIR}/src/*.h"
  "${rcheevos_SOURCE_DIR}/src/rcheevos/*.c"
  "${rcheevos_SOURCE_DIR}/src/rcheevos/*.h"
  "${rcheevos_SOURCE_DIR}/src/rapi/*.c"
  "${rcheevos_SOURCE_DIR}/src/rapi/*.h"
  "${rcheevos_SOURCE_DIR}/src/rhash/*.c"
  "${rcheevos_SOURCE_DIR}/src/rhash/*.h"
)

list(REMOVE_ITEM rcheevos_sources
  "${rcheevos_SOURCE_DIR}/src/rc_libretro.c"
  "${rcheevos_SOURCE_DIR}/src/rhash/hash_encrypted.c"
  "${rcheevos_SOURCE_DIR}/src/rhash/hash_rom.c"
  "${rcheevos_SOURCE_DIR}/src/rhash/hash_zip.c"
)

add_library(rcheevos STATIC ${rcheevos_sources})

target_include_directories(rcheevos PUBLIC "${rcheevos_SOURCE_DIR}/include")
target_compile_definitions(rcheevos PRIVATE "RC_DISABLE_LUA=1" "RCHEEVOS_URL_SSL")
target_compile_definitions(rcheevos PRIVATE "RC_CLIENT_SUPPORTS_HASH")
target_compile_definitions(rcheevos PRIVATE "RC_CLIENT_SUPPORTS_EXTERNAL")
target_compile_definitions(rcheevos PRIVATE "RC_HASH_NO_ENCRYPTED")
target_compile_definitions(rcheevos PRIVATE "RC_HASH_NO_ROM")
target_compile_definitions(rcheevos PRIVATE "RC_HASH_NO_ZIP")
if(CMAKE_SYSTEM_NAME MATCHES "Windows")
  target_compile_definitions(rcheevos PRIVATE "RC_CLIENT_SUPPORTS_RAINTEGRATION")
  target_compile_definitions(rcheevos PRIVATE "_CRT_SECURE_NO_WARNINGS")
endif()
