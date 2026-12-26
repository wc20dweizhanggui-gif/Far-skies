# Publish Far Skies on GitHub

This kit has two parts. **Far-Skies** contains the repository. **release-assets** contains the three downloads for players. Keep this checklist and RELEASE-NOTES.md outside the repository.

## 1. Create a public repository

Open https://github.com/new and use the following details.

**Repository name**

Far-Skies

**Description**

Explore procedurally generated cube planets, pilot the Kestrel and prospect for ore on tiny moons. An independent Fabric fork of Cubism for Minecraft Java 26.4 and 26.4.1.

**Suggested topics**

`minecraft` `fabric` `minecraft-mod` `world-generation` `space-exploration` `procedural-generation` `singleplayer`

Choose Public if you are ready to share it. Leave the automatic README, .gitignore and license options empty. These files or their equivalents are included. The MIT notice is retained in LICENSE-Cubism.txt. Review the credits, the license and your right to distribute the additions before publishing.

## 2. Upload the repository

Extract the ZIP. Open **Far-Skies** and upload its contents at the repository root, including .github and .gitignore. In the browser, use the upload link on the empty repository page. If hidden files are skipped, use GitHub Desktop or enable hidden files in your file manager. Check that README.md, src, resources and build.py appear at the top level.

**First commit message**

Add Far Skies 1.4.0 beta, a planetary exploration fork of Cubism

**Optional About section**

Add the topics above in the repository’s About settings. Keep Issues enabled for reports.

## 3. Create the beta release

Open Releases and create a release. Create the tag below on the branch containing the upload.

| Field | Value |
| --- | --- |
| Tag | `v1.4.0-beta` |
| Title | Far Skies 1.4.0 Beta — Rocky Moons and Field Notes |
| Description | Paste RELEASE-NOTES.md, omitting its first heading |
| Pre-release | Enabled |

Attach all three files in **release-assets**. The JAR is the playable mod, the HTML is the offline guide and SHA256SUMS.txt verifies both files. GitHub provides source archives from the tag.

Save a draft and preview the formatting. Check that the release includes the JAR and that the repository homepage displays all four screenshots. When ready, publish the pre-release and share its direct release page.

## 4. Before the next public build

The unchanged beta uses Cubism’s mod ID, author field and upstream project links. The README directs reports to your repository. Once its URL exists, update the fork's contact links in build.py and preserve Coolpick’s credit. Do not rename the mod ID casually, since existing saves and integrations can depend on it.

Reference guides

- https://docs.github.com/en/repositories/working-with-files/managing-files/adding-a-file-to-a-repository
- https://docs.github.com/en/repositories/releasing-projects-on-github/managing-releases-in-a-repository
