# 模型端部署与预处理说明

本文说明 FaceOS 中三个 ONNX 模型在 Android 端的部署方式、每帧图像的处理流程，以及
量化/输入分辨率相关的实验配置。对应源码位于 `app/src/main/java/com/oslab/faceos/ml/`。

## 1. 模型清单

| 模型文件 | 任务 | 输入 | 输出 | 引入位置 |
|---|---|---|---|---|
| `models/det_500m.onnx` | SCRFD-500M-KPS 人脸检测 | 1×3×S×S RGB，(x-127.5)/128，S 默认 640 | 9 个张量：stride 8/16/32 的 scores/bbox/kps | `ScrfdDetector` |
| `models/edgeface_xxs.onnx` | EdgeFace-XXS 人脸识别 | 1×3×112×112 RGB，(x-127.5)/128 | 512 维特征（类内做 L2 归一化） | `EdgeFaceRecognizer` |
| `models/minifasnet_v2.onnx` | MiniFASNetV2 活体检测 | 1×3×80×80 **BGR**，像素值 0~255 | 3 类 logits（PRINT / LIVE / REPLAY） | `MiniFasNetDetector` |

所有模型通过 ONNX Runtime Android 以 CPU 推理执行，Session 默认 `intraOpThreads = 2`；
模型文件放在 `app/src/main/assets/models/`，由 `ml/OnnxModel.kt` 统一从 assets 加载并管理 Session。
RGB/BGR 通道排列与归一化也集中在 `packNchw`，保留各模型原有的输入约定。

## 2. 单帧处理流水线

```
CameraX ImageAnalysis
  └─ FrameAnalyzer：RGBA 打包 + 最近邻缩放到 ≤480×360（保证 Binder 单次事务 <1MB）
       └─ Binder（Messenger）送入 :infer 进程
            └─ InferenceEngine.analyze
                 1. RGBA → Bitmap，按 rotationDegrees 旋转为正向
                 2. ScrfdDetector.detect
                      letterbox 到 S×S，RGB 归一化，输出按 stride 解码 + NMS
                 3. 取面积最大的一张脸：
                      a. MiniFasNetDetector.detect
                         - 以检测框中心按长边 × 2.7 裁剪成正方形，尺寸受图像短边限制，贴近边缘时将窗口平移到图像内
                         - 缩放到 80×80，按 BGR 顺序、保持 0~255 送入模型
                         - softmax 后 liveScore = probs[1]
                         - 7 帧滑动窗口：中位数 ≥ 0.50 且至少 4 帧判活
                      b. FaceAligner.align
                         - 用 SCRFD 的 5 个关键点求解 2D 相似变换（Umeyama 闭式解）
                         - warp 到 ArcFace 112×112 五点模板
                      c. EdgeFaceRecognizer.embed
                         - 对齐图 RGB 归一化、L2 归一化 512 维特征
                         - 与本地人脸库做余弦相似度匹配，阈值 0.40
```

阈值与裁剪倍数集中在 `ml/Config.kt`。

## 3. 量化与输入分辨率实验

- 仓库中同时保留了 `*_int8.onnx` / `*_fp16.onnx` 量化产物用于对比评估。
- 当前 ONNX Runtime Android 不支持动态量化卷积产生的 `ConvInteger` 算子，
  因此运行时实际仍加载 FP32 模型（见 README「模型」一节说明）。
- 检测输入分辨率支持在 640 / 480 / 320 之间运行时切换（`InferenceEngine.setDetInputSize`），
  通过调试广播 `detsize` 触发，用于对比精度与延迟。
- 活体分数与识别相似度阈值需用真机采集样本标定，当前默认值见 `Config.kt`。
