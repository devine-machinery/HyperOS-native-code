"""Offline reconstruction of MiWLC dense network from supplied TFLite weights.
Input must be the 31 raw features in the original order; no package scanner included.
Not validated against Xiaomi's runtime. Requires numpy.
"""
from pathlib import Path
import numpy as np
W=np.load(Path(__file__).with_name('miwlc_weights.npz'))
def predict(features):
    x=np.asarray(features,dtype=np.float32)
    if x.shape != (31,): raise ValueError('Expected exactly 31 raw features')
    x=x/W['normalization']
    for i in range(4):
        n='sequential/dense'+(f'_{i}' if i else '')
        x=W[n+'/MatMul']@x+W[n+'/BiasAdd/ReadVariableOp']
        if i<3:x=np.maximum(x,0)
    score=float(1/(1+np.exp(-np.clip(x[0],-80,80))))
    return score, 1 if score<0.5 else 2
if __name__=='__main__': print('Synthetic zero-vector smoke test:',predict(np.zeros(31)))
