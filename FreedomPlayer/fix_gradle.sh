#!/bin/bash
for file in feature-player/build.gradle.kts feature-browser/build.gradle.kts; do
  sed -i '/kotlinOptions/a \
    buildFeatures {\n        compose = true\n    }\n    composeOptions {\n        kotlinCompilerExtensionVersion = "1.5.8"\n    }' $file
  
  echo 'dependencies { implementation(platform("androidx.compose:compose-bom:2023.08.00")); implementation("androidx.compose.ui:ui"); implementation("androidx.compose.foundation:foundation"); }' >> $file
done
