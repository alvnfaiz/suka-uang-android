#!/usr/bin/env bash
set -euo pipefail

for setting in IOS_TEAM_ID IOS_DISTRIBUTION_P12 IOS_DISTRIBUTION_PASSWORD IOS_PROVISIONING_PROFILE ASC_KEY_ID ASC_ISSUER_ID ASC_PRIVATE_KEY; do
  if [[ -z "${!setting}" ]]; then
    echo "::error::Configure $setting in the GitHub testflight environment."
    exit 1
  fi
done

umask 077
work=$(mktemp -d "$RUNNER_TEMP/sukauang-signing.XXXXXX")
keychain="$work/signing.keychain-db"
keychain_password=$(openssl rand -hex 24)
bundle_id=id.biz.afz.sukauang
profile_destination=
trap 'security delete-keychain "$keychain" 2>/dev/null || true; if [[ -n "$profile_destination" ]]; then rm -f "$profile_destination"; fi; rm -rf "$work"' EXIT

printf '%s' "$IOS_DISTRIBUTION_P12" | base64 -D > "$work/distribution.p12"
printf '%s' "$IOS_PROVISIONING_PROFILE" | base64 -D > "$work/app.mobileprovision"
security cms -D -i "$work/app.mobileprovision" -o "$work/profile.plist"
profile_uuid=$(/usr/libexec/PlistBuddy -c 'Print UUID' "$work/profile.plist")
app_id=$(/usr/libexec/PlistBuddy -c 'Print Entitlements:application-identifier' "$work/profile.plist")
if [[ "$app_id" != "$IOS_TEAM_ID.$bundle_id" ]]; then
  echo "::error::The provisioning profile must match $IOS_TEAM_ID.$bundle_id."
  exit 1
fi

profile_directory="$HOME/Library/Developer/Xcode/UserData/Provisioning Profiles"
mkdir -p "$profile_directory"
profile_destination="$profile_directory/$profile_uuid.mobileprovision"
cp "$work/app.mobileprovision" "$profile_destination"

security create-keychain -p "$keychain_password" "$keychain"
security set-keychain-settings -lut 3600 "$keychain"
security unlock-keychain -p "$keychain_password" "$keychain"
security import "$work/distribution.p12" -P "$IOS_DISTRIBUTION_PASSWORD" -A -t cert -f pkcs12 -k "$keychain"
security list-keychains -d user -s "$keychain" "$HOME/Library/Keychains/login.keychain-db"
security set-key-partition-list -S apple-tool:,apple: -k "$keychain_password" "$keychain" >/dev/null
mkdir "$work/private_keys"
printf '%s\n' "$ASC_PRIVATE_KEY" > "$work/private_keys/AuthKey_$ASC_KEY_ID.p8"
unset ASC_PRIVATE_KEY IOS_DISTRIBUTION_P12 IOS_DISTRIBUTION_PASSWORD IOS_PROVISIONING_PROFILE

xcode_path=$(find /Applications -maxdepth 1 -name 'Xcode_26*.app' | sort -V | tail -n 1)
if [[ -z "$xcode_path" ]]; then
  echo "::error::Xcode 26 is required for App Store Connect."
  exit 1
fi
export DEVELOPER_DIR="$xcode_path/Contents/Developer"
xcodebuild -version

flutter build ios --config-only --release --no-codesign --no-pub \
  --build-number "$GITHUB_RUN_NUMBER.$GITHUB_RUN_ATTEMPT"

xcodebuild archive -workspace ios/Runner.xcworkspace -scheme Runner \
  -configuration Release -destination 'generic/platform=iOS' \
  -archivePath "$work/SukaUang.xcarchive" \
  DEVELOPMENT_TEAM="$IOS_TEAM_ID" CODE_SIGN_STYLE=Manual \
  'CODE_SIGN_IDENTITY[sdk=iphoneos*]=Apple Distribution' \
  PROVISIONING_PROFILE_SPECIFIER="$profile_uuid"

options="$work/ExportOptions.plist"
plutil -create xml1 "$options"
plutil -insert method -string app-store-connect "$options"
plutil -insert destination -string export "$options"
plutil -insert signingStyle -string manual "$options"
plutil -insert teamID -string "$IOS_TEAM_ID" "$options"
plutil -insert signingCertificate -string 'Apple Distribution' "$options"
plutil -insert provisioningProfiles -json '{}' "$options"
/usr/libexec/PlistBuddy -c "Add :provisioningProfiles:$bundle_id string $profile_uuid" "$options"
xcodebuild -exportArchive -archivePath "$work/SukaUang.xcarchive" \
  -exportPath "$work/export" -exportOptionsPlist "$options"

ipa=("$work"/export/*.ipa)
test -f "${ipa[0]}"
cd "$work"
xcrun altool --upload-app --type ios --file "${ipa[0]}" \
  --apiKey "$ASC_KEY_ID" --apiIssuer "$ASC_ISSUER_ID"
