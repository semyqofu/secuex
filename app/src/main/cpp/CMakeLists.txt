cmake_minimum_required(VERSION 3.22.1)
project(secuex_asr LANGUAGES C CXX)

set(CMAKE_CXX_STANDARD 17)
set(CMAKE_CXX_STANDARD_REQUIRED ON)

set(TINYASR_STATIC_LIB "${CMAKE_CURRENT_SOURCE_DIR}/prebuilt/${ANDROID_ABI}/libtinyasr.a")
if(NOT EXISTS "${TINYASR_STATIC_LIB}")
    message(FATAL_ERROR "Missing ${TINYASR_STATIC_LIB}. Run scripts/build-tinyasr.sh first.")
endif()

add_library(tinyasr STATIC IMPORTED)
set_target_properties(tinyasr PROPERTIES
    IMPORTED_LOCATION "${TINYASR_STATIC_LIB}"
)

add_library(secuex_asr SHARED
    secuex_asr_jni.cpp
)

target_include_directories(secuex_asr PRIVATE
    "${CMAKE_CURRENT_SOURCE_DIR}"
)

target_compile_options(secuex_asr PRIVATE
    -O3
    -Wall
    -Wextra
)

target_link_options(secuex_asr PRIVATE
    "-Wl,-z,max-page-size=16384"
)

find_library(log-lib log)

target_link_libraries(secuex_asr PRIVATE
    tinyasr
    ${log-lib}
    m
    dl
)
