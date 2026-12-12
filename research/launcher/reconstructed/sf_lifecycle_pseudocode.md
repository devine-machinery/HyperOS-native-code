# SF lifecycle — architecture reconstruction, not recovered source

Evidence: Dart SfAnimDelegate.canUseSfMode (.338 0x1aa3d80), tryStartSf,
_prepareAndStartSf, _awaitIconsDrawn, _selectValidAppSurface, SfAnimStrategy,
SfAnimParamsBuilder.build; Rust SfAnim::start_animation, build_cancel_transaction,
SfAnimScManager::{draw_icon_from_pixels,reparent_icons_to_home,release_all_icon_layers},
SfAnimCallbackImpl::handle_status and dlsym strings. Exact field types, object-pool values and branch predicates not all resolved.

Conceptual flow, not a literal recovered function:

```
if !native_sf_capability or scenario_is_ineligible:
    local_folme_transition()
else:
    prepare_icon_layers_and_app_surface()
    build_native_animation_parameters()
    start_native_sf_animation()
    receive_lifecycle_and_parameter_callbacks()
    if retargeted: adjust_or_transfer_to_local_transition()
    release_layers_after_committed_transaction_or_fallback()
```

canUseSfMode logs: animator_duration_scale=0; SF unsupported or disabled;
not SF-eligible icon; no iconInfo; offscreen; quick switching; global, half,
double or multiple split; translucent widget launch; pair launch; dock mode;
invalid app surface during CLOSE_TO_HOME; element pop; rotation guard.
Not every condition applies to every animation; some have exception branches.
The extracted strings and ARM64 control flow are the evidence, not this sketch.
