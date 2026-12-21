# Building with local assets

The repository tracks the code, models, recipes, and translations. The full release JAR also includes textures, audio, and the bundled worlds. Use the GitHub release to play.

For development, generate resources from your local asset sources:

~~~powershell
python tools/prepare_assets.py --guns "C:/path/to/Classic/item" --zombierool "D:/Dev/ZombieRool" --minecraft "C:/path/to/client-1.20.1.jar"
java tools/PreparePerkAssets.java
.\gradlew.bat build
~~~

Perk source images go in `local-assets/texture/perks/`. The preparation tool reduces each front to 16×32 and splits it into two block textures. Custom weapon sprites use 16×16 PNGs. The Texture Kit supports additional sizes.
