# Luma Classic

A complete template for the recovered keyboard engine, retaining the reference
default appearance. It includes 82 files: portrait and landscape key backgrounds,
function keys, toolbar icons, previews, Roboto, and the bundled optional key sound.
Sound/effects remain controlled by the recovered preferences and feature flags.

`luma-classic.json` is a small, reviewable patch over the authorized Default.zip.
It corrects the period-key mapping, convenient-toolbar bitmap filename and
settings-icon extension. Disabled sample lens/effect names are not advertised as
included animations. The archive identifier remains `Default` because the source
bootstraps that directory; the theme model's display name is `Luma Classic`.

`prepare.py` installs the generated archive into the actual client assets. The
runtime inspection checks the saved model and extracted portrait/landscape keys
alongside real input-method typing checks. A format validation alone does not
establish that the template was applied on a device.
