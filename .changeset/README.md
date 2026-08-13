# Changesets

This repo uses [changesets](https://github.com/changesets/changesets) to manage
versioning and changelogs. All Maven modules version together, tracked by the
root package version, which `yarn changeset:version` syncs into
`gradle.properties` (`VERSION_NAME`).

To record a change, run `yarn changeset` and commit the generated file.
Merging the resulting "Version Packages" PR tags the release, creates the
GitHub release, and publishes every module to Maven Central.
