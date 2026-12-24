@echo off
setlocal
cd /d "%~dp0"
set REPO=https://github.com/Vee198/Garmin_Facewatch_and_Phone_Theme.git
where git >nul 2>nul || (echo STOPPED: Git is not installed. Get it from https://git-scm.com & goto end)
if exist source.zip (
  echo [1/4] Unpacking source.zip
  tar -xf source.zip || (echo STOPPED: could not unpack source.zip & goto end)
  del source.zip
)
echo [2/4] Preparing git
if not exist .git (
  git init -q || goto fail
  git symbolic-ref HEAD refs/heads/main
  git remote add origin %REPO%
)
git fetch -q origin || (echo STOPPED: cannot reach GitHub or not signed in & goto end)
git rev-parse -q --verify HEAD >nul 2>nul
if errorlevel 1 (
  git rev-parse -q --verify origin/main >nul 2>nul && git reset -q origin/main
)
echo [3/4] Saving changes
git add --ignore-removal . || goto fail
git diff --cached --quiet && (echo Nothing new to save) || git commit -q -m "Cat theme for phone and Garmin cats" || goto fail
echo [4/4] Uploading
git push -u origin main || goto fail
echo DONE
goto end
:fail
echo STOPPED: see the message above
:end
pause
