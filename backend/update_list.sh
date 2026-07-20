#!/bin/bash
file="$1"

# Update card header to fz-page-header
perl -i -0pe 's/<div class="card">\s*<div class="card-header">\s*<h4 class="card-title">([^<]+)<\/h4>\s*<\/div>\s*<div class="card-body">/<div class="fz-page-header">\n                            <div>\n                                <h4>$1<\/h4>\n                                <p>Manage your items<\/p>\n                            <\/div>\n                            <a href="add_'"$(basename "$file" list_)" class="btn-fz-primary">\n                                <i class="fa fa-plus"><\/i> Add New\n                            <\/a>\n                        <\/div>\n                        <div class="fz-card">\n                            <div class="fz-card-body">/s' "$file"

# Update table class
perl -i -pe 's/<table id="example">/<table id="example" class="fz-table w-100">/g' "$file"

# Update badges
perl -i -pe 's/class="badge light badge-success"/class="fz-badge-success"/g' "$file"
perl -i -pe 's/class="badge light badge-danger"/class="fz-badge-danger"/g' "$file"

# Update buttons  
perl -i -pe 's/class="btn btn-primary shadow btn-xs sharp(?: mr-1)?"/class="btn-fz-edit"/g' "$file"
perl -i -pe 's/class="btn btn-danger shadow btn-xs sharp(?: mr-1)?"/class="btn-fz-danger"/g' "$file"
perl -i -pe 's/class="btn btn-info shadow btn-xs sharp(?: mr-1)?"/class="btn-fz-info"/g' "$file"

