# Generates client bindings for the Wayland protocol extensions Dolphin uses. The protocol
# descriptions are vendored in wayland-protocols/, so only wayland-scanner is needed from the
# system.

project(wayland-protocols C)

find_program(WAYLAND_SCANNER wayland-scanner)
if(NOT WAYLAND_SCANNER)
  return()
endif()

set(protocols
  staging/content-type/content-type-v1
  staging/pointer-warp/pointer-warp-v1
  unstable/pointer-constraints/pointer-constraints-unstable-v1
  unstable/relative-pointer/relative-pointer-unstable-v1
)

set(include_dir "${PROJECT_BINARY_DIR}/include")
file(MAKE_DIRECTORY "${include_dir}")

set(sources)
foreach(protocol IN LISTS protocols)
  get_filename_component(name "${protocol}" NAME)
  set(xml "${PROJECT_SOURCE_DIR}/wayland-protocols/${protocol}.xml")
  set(header "${include_dir}/${name}-client-protocol.h")
  set(code "${PROJECT_BINARY_DIR}/${name}-protocol.c")
  add_custom_command(
    OUTPUT "${header}" "${code}"
    COMMAND ${WAYLAND_SCANNER} client-header "${xml}" "${header}"
    COMMAND ${WAYLAND_SCANNER} private-code "${xml}" "${code}"
    DEPENDS "${xml}"
    VERBATIM
  )
  list(APPEND sources "${header}" "${code}")
endforeach()

add_library(wayland_protocols STATIC ${sources})
target_include_directories(wayland_protocols PUBLIC "${include_dir}")
target_link_libraries(wayland_protocols PUBLIC PkgConfig::WAYLAND_CLIENT)
