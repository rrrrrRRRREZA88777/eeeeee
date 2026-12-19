#!/usr/bin/env python3
"""Dependency-free per-class detection metrics using greedy IoU matching."""
import argparse, csv
from collections import defaultdict

def load(path):
    result=defaultdict(list)
    with open(path, newline='', encoding='utf-8-sig') as f:
        for row in csv.DictReader(f):
            b=tuple(float(row[k]) for k in ('x1','y1','x2','y2'))
            if b[2] <= b[0] or b[3] <= b[1]: raise ValueError(f'Invalid box: {row}')
            result[(row['image_id'],row['class'])].append(b)
    return result

def iou(a,b):
    x1,y1=max(a[0],b[0]),max(a[1],b[1]); x2,y2=min(a[2],b[2]),min(a[3],b[3])
    inter=max(0,x2-x1)*max(0,y2-y1)
    aa=(a[2]-a[0])*(a[3]-a[1]); ab=(b[2]-b[0])*(b[3]-b[1])
    return inter/max(1e-12,aa+ab-inter)

def main():
    ap=argparse.ArgumentParser(); ap.add_argument('--gt',required=True); ap.add_argument('--pred',required=True); ap.add_argument('--iou',type=float,default=.5); args=ap.parse_args()
    gt,pred=load(args.gt),load(args.pred)
    for cls in sorted({c for _,c in set(gt)|set(pred)}):
        tp=fp=fn=0
        for key in {k for k in set(gt)|set(pred) if k[1]==cls}:
            truth,guesses=gt.get(key,[]),pred.get(key,[])
            pairs=sorted(((iou(g,t),gi,ti) for gi,g in enumerate(guesses) for ti,t in enumerate(truth)),reverse=True)
            used_g=set(); used_t=set()
            for score,gi,ti in pairs:
                if score<args.iou: break
                if gi not in used_g and ti not in used_t: used_g.add(gi); used_t.add(ti)
            tp+=len(used_g); fp+=len(guesses)-len(used_g); fn+=len(truth)-len(used_t)
        p=tp/(tp+fp) if tp+fp else 0; r=tp/(tp+fn) if tp+fn else 0; f=2*p*r/(p+r) if p+r else 0
        print(f'{cls}: TP={tp} FP={fp} FN={fn} Precision={p:.4f} Recall={r:.4f} F1={f:.4f}')
if __name__=='__main__': main()
