dolphin_fetchcontent_declare(
    miniupnpc
    GIT_REPOSITORY https://github.com/miniupnp/miniupnp.git
    GIT_TAG e1db7c47295d38b2b416c892779dae9afa434016 # miniupnpc_2_3_5
    GIT_SHALLOW TRUE
    SOURCE_SUBDIR miniupnpc
)

set(UPNPC_BUILD_STATIC ON)
set(UPNPC_BUILD_SHARED OFF)
set(UPNPC_BUILD_TESTS OFF)
set(UPNPC_BUILD_SAMPLE OFF)
set(UPNPC_NO_INSTALL ON)

FetchContent_MakeAvailable(miniupnpc)

add_library(Miniupnpc::miniupnpc ALIAS libminiupnpc-static)
