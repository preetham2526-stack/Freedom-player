cmake_minimum_required(VERSION 3.22.1)
project("freedom_thumbnailer")

set(JNILIBS_DIR "${CMAKE_CURRENT_SOURCE_DIR}/../jniLibs/${ANDROID_ABI}")

add_library(avutil SHARED IMPORTED)
set_target_properties(avutil PROPERTIES IMPORTED_LOCATION "${JNILIBS_DIR}/libavutil.so")

add_library(avcodec SHARED IMPORTED)
set_target_properties(avcodec PROPERTIES IMPORTED_LOCATION "${JNILIBS_DIR}/libavcodec.so")

add_library(avformat SHARED IMPORTED)
set_target_properties(avformat PROPERTIES IMPORTED_LOCATION "${JNILIBS_DIR}/libavformat.so")

add_library(swscale SHARED IMPORTED)
set_target_properties(swscale PROPERTIES IMPORTED_LOCATION "${JNILIBS_DIR}/libswscale.so")

add_library(freedom_thumbnailer SHARED
    ThumbnailExtractorJNI.cpp
)

target_include_directories(freedom_thumbnailer PRIVATE
    "${CMAKE_CURRENT_SOURCE_DIR}/include"
)

find_library(log-lib log)
find_library(jnigraphics-lib jnigraphics)

target_link_libraries(freedom_thumbnailer
    avformat
    avcodec
    avutil
    swscale
    ${log-lib}
    ${jnigraphics-lib}
)
