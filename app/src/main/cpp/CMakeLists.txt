cmake_minimum_required(VERSION 3.22.1)
project("tw_core_native" LANGUAGES CXX)

set(CMAKE_CXX_STANDARD 20)
set(CMAKE_CXX_STANDARD_REQUIRED ON)
set(CMAKE_CXX_EXTENSIONS OFF)

add_library(
    tw_core_native
    SHARED
    tw_core_native.cpp
)

target_compile_options(tw_core_native PRIVATE
    -O3
    -Wall
    -Wextra
    -fvisibility=hidden
    -ffunction-sections
    -fdata-sections
)

target_link_options(tw_core_native PRIVATE
    -Wl,--gc-sections
    -Wl,-z,max-page-size=16384
    -s
)

find_library(log-lib log)

target_link_libraries(
    tw_core_native
    ${log-lib}
)
