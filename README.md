### Git local setup

Configure your Git identity locally to use it only for this project:

`git config --local user.name "Bucktooth5830"
git config --local user.email "clement.rademakers@cpe.fr"`

### Add files

Push files to this repository using SSH or HTTPS. If you're unsure, we recommend SSH.

- [SSH](https://gitlab.com/pinpon-group/pinpon#)
- [HTTPS](https://gitlab.com/pinpon-group/pinpon#)

[How to use SSH keys](https://gitlab.com/help/user/ssh.md)?

### Create a new repository

`git clone git@gitlab.com:pinpon-group/pinpon.git
cd pinpon
git switch --create main
touch README.md
git add README.md
git commit -m "add README"
git push --set-upstream origin main`

### Push an existing folder

### Go to your folder

`cd existing_folder`

### Configure the Git repository

`git init --initial-branch=main --object-format=sha1
git remote add origin git@gitlab.com:pinpon-group/pinpon.git
git add .
git commit -m "Initial commit"
git push --set-upstream origin main`

### Push an existing Git repository

### Go to your repository

`cd existing_repo`

### Configure the Git repository

`git remote rename origin old-origin
git remote add origin git@gitlab.com:pinpon-group/pinpon.git
git push --set-upstream origin --all
git push --set-upstream origin --tags`