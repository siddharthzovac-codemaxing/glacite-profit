# Publishing Glacite Profit (Fabric 1.21.4) to Modrinth

1. Create a new project on **modrinth.com** → **Create Project**.
2. Use the ready-made metadata from `src/main/resources/modrinth.json`:
   - **Loader**: Fabric
   - **Game Version**: 1.21.4
   - **Required Dependency**: Fabric API (`P7dR8mSH`)
   - **Environment**: Client-side required, Server unsupported
   - **License**: MIT
   - **Categories**: Utility, Economy
3. Upload `build/libs/glaciteprofit-2.0.0.jar` manually, **or** run:
   ```bash
   MODRINTH_TOKEN=your_token ./gradlew modrinth
   ```
   (Minotaur is pre-configured with `uploadFile = tasks.remapJar`.)
