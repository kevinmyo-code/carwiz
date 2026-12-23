from pathlib import Path

import numpy as np
import torch
from PIL import Image
from transformers import Owlv2ForObjectDetection, Owlv2Processor, Sam2Model, Sam2Processor

from car_builder.sightings import Box, Sighting, Thing
from car_builder.weights import OWLV2, SAM2

LEAST_SCORE = 0.2


class OwlAndSam:
    def __init__(self) -> None:
        self.device = "cuda" if torch.cuda.is_available() else "cpu"
        self.owl_input = Owlv2Processor.from_pretrained(OWLV2.name, revision=OWLV2.revision)
        self.owl = Owlv2ForObjectDetection.from_pretrained(OWLV2.name, revision=OWLV2.revision).to(self.device).eval()
        self.sam_input = Sam2Processor.from_pretrained(SAM2.name, revision=SAM2.revision)
        self.sam = Sam2Model.from_pretrained(SAM2.name, revision=SAM2.revision).to(self.device).eval()

    @torch.inference_mode()
    def spot(self, photo: Path) -> list[Sighting]:
        picture = opened(photo)
        things = list(Thing)
        asked = self.owl_input(text=[[str(thing) for thing in things]], images=picture, return_tensors="pt").to(self.device)
        answer = self.owl(**asked)
        scores = answer.logits[0].sigmoid().cpu()
        side = max(picture.size)
        boxes = (answer.pred_boxes[0].cpu() * side).tolist()
        return [
            Sighting(things[thing], float(scores[box, thing]), box_in_photo(boxes[box], picture.size))
            for box, thing in (scores > LEAST_SCORE).nonzero().tolist()
        ]

    @torch.inference_mode()
    def cut_out(self, photo: Path, boxes: list[Box]) -> np.ndarray:
        corners = [[[box.left, box.top, box.right, box.bottom] for box in boxes]]
        asked = self.sam_input(images=opened(photo), input_boxes=corners, return_tensors="pt").to(self.device)
        answer = self.sam(**asked, multimask_output=False)
        masks = self.sam_input.post_process_masks(answer.pred_masks.cpu(), asked["original_sizes"].cpu())[0]
        return masks[:, 0].numpy().astype(bool)


def opened(photo: Path) -> Image.Image:
    with Image.open(photo) as stored:
        return stored.convert("RGB")


def box_in_photo(box: list[float], size: tuple[int, int]) -> Box:
    middle_x, middle_y, width, height = box
    return Box(
        max(middle_x - width / 2, 0),
        max(middle_y - height / 2, 0),
        min(middle_x + width / 2, size[0]),
        min(middle_y + height / 2, size[1]),
    )
