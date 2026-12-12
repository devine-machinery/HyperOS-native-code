// Semantic reconstructions of selected machine instructions; not Xiaomi source.
// libheifrust.so, 0x132860..0x13287c
unsigned heif_version_number_reconstructed() { return 0x01140100; }
int heif_major_reconstructed() { return 1; }
int heif_minor_reconstructed() { return 20; }
int heif_maintenance_reconstructed() { return 1; }
// libapp_gallery.so, 0x1e399cc: tail branch to SurfaceControlTransaction_set_hdr_dimmer_rt@plt.
// Signature not recovered.
// libHyperSurfaceView.so, 0x6a164/0x6a168: tail branches to named C++ methods, not no-ops.
// libmiffmpeg.so, 0x4763f4
unsigned avcodec_version_reconstructed() { return 0x003a5b64; }
