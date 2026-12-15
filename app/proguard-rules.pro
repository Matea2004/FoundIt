# R8 rules for the release build.
# Glide, Google Play services and AndroidX ship their own rules inside their libraries,
# and views used in XML layouts (ConnectorView) are kept automatically.

# Keep line numbers in crash stack traces readable.
-keepattributes SourceFile,LineNumberTable
-renamesourcefileattribute SourceFile
